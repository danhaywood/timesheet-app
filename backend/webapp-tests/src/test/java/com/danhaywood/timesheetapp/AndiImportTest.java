package com.danhaywood.timesheetapp;

import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.Consumer;

import jakarta.persistence.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static com.danhaywood.timesheetapp.ImportSession.Resolution.*;
import static org.assertj.core.api.Assertions.*;

@ActiveProfiles("default")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {"eclipselink.session-name=andi-test", "timesheet.password=fixture-test",
                "spring.datasource.url=${test.url.andi:jdbc:h2:mem:andi;DATABASE_TO_UPPER=false}"})
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class AndiImportTest {
    @Autowired AndiImport importer;
    @Autowired EntityManagerFactory factory;
    final ImportSession.Access operator = new ImportSession.Access("owner", "first");
    InvoicingPeriod.Scope scope;
    InvoicingPeriod.Scope dspScope;

    void write(Consumer<EntityManager> change) {
        try (var em = factory.createEntityManager()) {
            em.getTransaction().begin();
            change.accept(em);
            em.getTransaction().commit();
        }
    }

    @BeforeAll void catalogue() {
        write(em -> {
            var andi = TimesheetOwner.wholeMinutes("Andi", true);
            var ecp = new Client("ECP", true, Client.TicketPolicy.OPTIONAL);
            var dsp = new Client("DSP", true, Client.TicketPolicy.ITEMISED);
            var target = new Project(ecp, "BA-CM (MAINT)", "#123456", null, 0);
            target.edit("Renamed maintenance", "#123456", null);
            var other = new Project(dsp, "OTHER", "#123456", null, 1);
            var ticket = new Ticket(ecp, "KEEP");
            var range = new InvoicingPeriod(ecp, "Test", LocalDate.parse("2026-04-01"), LocalDate.parse("2026-05-31"));
            var wrong = new InvoicingPeriod(dsp, "Test", range.getStartDate(), range.getEndDate());
            var day = new WorkingDay(andi, LocalDate.parse("2026-05-01"));
            for (var entity : List.of(andi, ecp, dsp, target, other, ticket, range, wrong, day)) em.persist(entity);
            day.addEntry(target, 3600, LocalTime.of(10, 0), "protected").addTicket(ticket);
            day.addEntry(other, 3600, LocalTime.of(11, 0), "other");
            day.addEntry(other, 600, LocalTime.NOON, "later");
            em.flush();
            scope = range.scope();
            dspScope = wrong.scope();
        });
    }

    AndiImport.Review preview(String input) { return importer.preview(operator, scope, input); }

    void save(AndiImport.Review review) { importer.confirm(operator, scope, review, review.source()); }

    @Test void importsTheWorkbookAndMatchesReorderedTimesWithoutChangingNotes() throws Exception {
        var source = AndiSheetTest.april();
        var review = preview(source);
        assertThat(review.blockedReason()).isNull();
        save(review);
        assertThatIllegalArgumentException().isThrownBy(() -> save(review));
        try (var em = factory.createEntityManager()) {
            assertThat(em.createQuery("select a from Activity a where a.day.date < :may", Activity.class)
                    .setParameter("may", LocalDate.of(2026, 5, 1)).getResultList())
                    .hasSize(57).allMatch(a -> a.getOrigin() == Activity.Origin.IMPORT);
        }
        var reversed = source.lines().skip(1)
                .map(line -> String.join("\t", Arrays.copyOf(line.split("\t"), 4))).toList().reversed();
        var repeat = preview(String.join("\n", reversed));
        assertThat(repeat.blockedReason()).contains("Nothing");
        assertThat(repeat.counts()).contains("57 already recorded");
        assertThat(repeat.preview().days()).hasSize(23);
        var saved = repeat.preview().days().stream().flatMap(d -> d.existing().stream()).toList();
        assertThat(saved).hasSize(57).allMatch(a -> a.eligible() && a.tickets().isEmpty() && a.notes() != null);
        assertThat(saved.stream().mapToLong(AndiImport.Existing::seconds).sum()).isEqualTo(5825 * 60);
        assertThat(repeat.preview().days().getLast().existing()).extracting(AndiImport.Existing::notes)
                .containsExactlyInAnyOrder("CAUSEWAY-3996/3997 Layout Patching", "ESPCWY-43 Command Replay Tooling");
    }

    @Test void protectsOtherProjectsTicketsAndUnscheduledWork() {
        var date = LocalDate.parse("2026-05-01");
        for (var times : List.of("09:30\t10:01", "10:00\t11:00", "11:59\t12:30")) {
            var review = preview(date + "\t" + times + "\t01:00\n2026-05-02\t10:00\t11:00\t01:00");
            assertThat(review.unresolved().getFirst().choices()).containsExactly(SKIP);
            assertThatIllegalArgumentException().isThrownBy(() -> review.resolve(date, REPLACE));
            assertThatIllegalArgumentException().isThrownBy(() -> review.resolve(date, APPEND));
            assertThatIllegalArgumentException().isThrownBy(() -> save(review));
        }
        var source = date + "\t09:00\t10:01\t01:01\n2026-05-02\t10:00\t11:00\t00:59";
        save(preview(source).resolve(date, SKIP));
        var days = preview(source).preview().days();
        assertThat(days.getFirst().existing()).extracting(AndiImport.Existing::notes)
                .containsExactlyInAnyOrder("protected", "other", "later");
        assertThat(days.getLast().existing().getFirst().seconds()).isEqualTo(3600);
    }

    @Test void preservesMatchesAndRequiresExplicitDecisionsForPartialDays() {
        var date = LocalDate.parse("2026-05-03");
        var first = date + "\t09:00\t10:00\t01:00";
        var second = "2026-05-04\t09:00\t10:00\t01:00";
        save(preview(first + "\t".repeat(12) + "Original\n" + second + "\t".repeat(12) + "Keep"));
        var source = first.replace("09:00", "09:01") + "\n" + second + "\n2026-05-04\t11:00\t12:00\t01:00";
        var review = preview(source);
        assertThat(review.unresolved()).hasSize(2);
        assertThat(review.unresolved().getFirst().choices()).containsExactly(REPLACE, SKIP);
        var original = review.unresolved().getLast().existing().getFirst();
        var ready = review.resolve(date, SKIP).resolve(date, REPLACE).resolve(date.plusDays(1), APPEND);
        assertThat(ready.removals()).extracting(AndiImport.Existing::notes).containsExactly("Original");
        assertThat(ready.additions()).hasSize(2);
        save(ready);
        var partial = preview(second);
        assertThat(partial.unresolved().getFirst().existing()).contains(original);
        assertThat(partial.resolve(date.plusDays(1), APPEND).blockedReason()).contains("Nothing");
        save(partial.resolve(date.plusDays(1), REPLACE));
        assertThat(preview(second).preview().days().getFirst().existing()).containsExactly(original);
    }

    @Test void rejectsStaleInputSessionsPeriodsAndConcurrentEdits() {
        var source = "2026-05-05\t09:00\t10:00\t01:00";
        var review = preview(source);
        assertThatThrownBy(() -> importer.confirm(new ImportSession.Access("owner", "other"), scope, review, source))
                .isInstanceOf(SecurityException.class);
        assertThatIllegalArgumentException().isThrownBy(() -> importer.confirm(operator, scope, review, source + " "));
        assertThatIllegalArgumentException().isThrownBy(() -> importer.preview(operator, dspScope, source));
        assertThatIllegalArgumentException().isThrownBy(() ->
                save(new AndiImport.Review(operator, Instant.EPOCH, source, review.preview(), Map.of())));
        save(preview(source.replace("09:00", "09:15")));
        assertThatIllegalArgumentException().isThrownBy(() -> save(review));
    }

    @Test void rechecksDestinationAndPeriodRevisions() {
        var date = LocalDate.parse("2026-06-01");
        write(em -> em.persist(new InvoicingPeriod(em.createQuery("select c from Client c where c.name='ECP'", Client.class)
                .getSingleResult(), "June", date, date.plusDays(29))));
        InvoicingPeriod.Scope june;
        try (var em = factory.createEntityManager()) {
            june = em.createQuery("select p from InvoicingPeriod p where p.label='June'", InvoicingPeriod.class)
                    .getSingleResult().scope();
        }
        var source = date + "\t09:00\t10:00\t01:00";
        var initial = importer.preview(operator, june, source);
        Consumer<EntityManager> toggle = em -> em.createQuery(
                "select p from Project p where p.code='BA-CM (MNT)'", Project.class).getSingleResult().toggleActive();
        write(toggle);
        assertThatIllegalArgumentException().isThrownBy(() -> importer.preview(operator, june, source))
                .withMessageContaining("active BA-CM");
        write(toggle);
        assertThatIllegalArgumentException().isThrownBy(() -> importer.confirm(operator, june, initial, source));
        var current = importer.preview(operator, june, source);
        write(em -> em.createQuery("update InvoicingPeriod p set p.endDate=:endDate where p.label='June'")
                .setParameter("endDate", date.plusDays(28)).executeUpdate());
        assertThatIllegalArgumentException().isThrownBy(() -> importer.confirm(operator, june, current, source))
                .withMessageContaining("ECP invoicing period");
    }

    @Test void simultaneousConfirmationsWriteOnce() throws Exception {
        var review = preview("2026-05-06\t09:00\t10:00\t01:00");
        var barrier = new CyclicBarrier(2);
        Callable<Boolean> attempt = () -> {
            barrier.await(5, TimeUnit.SECONDS);
            try {
                save(review);
                return true;
            } catch (IllegalArgumentException stale) {
                return false;
            }
        };
        try (var pool = Executors.newFixedThreadPool(2)) {
            var one = pool.submit(attempt);
            var two = pool.submit(attempt);
            assertThat(List.of(one.get(), two.get())).containsExactlyInAnyOrder(true, false);
        }
        assertThat(preview(review.source()).counts()).contains("1 already recorded");
    }

    @Test void rollsBackReplacementsAndAdditionsOnLateFailure() {
        write(em -> em.createNativeQuery("ALTER TABLE ACTIVITY ADD CONSTRAINT reject_notes CHECK (NOTES <> 'Fail')")
                .executeUpdate());
        save(preview("2026-05-07\t09:00\t10:00\t01:00"));
        var source = "2026-05-07\t09:30\t10:30\t01:00" + "\t".repeat(12) + "New\n"
                + "2026-05-08\t09:00\t10:00\t01:00" + "\t".repeat(12) + "Fail";
        var ready = preview(source).resolve(LocalDate.parse("2026-05-07"), REPLACE);
        assertThatThrownBy(() -> save(ready)).isInstanceOf(PersistenceException.class);
        assertThat(preview(source).preview()).isEqualTo(ready.preview());
    }
}
