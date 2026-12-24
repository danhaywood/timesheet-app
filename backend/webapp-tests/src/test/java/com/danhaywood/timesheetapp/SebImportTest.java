package com.danhaywood.timesheetapp;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.*;
import java.util.concurrent.*;

import jakarta.persistence.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.*;
import static com.danhaywood.timesheetapp.ImportSession.Resolution.*;

@ActiveProfiles("default")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {"eclipselink.session-name=import-test", "timesheet.password=fixture-test",
                "spring.datasource.url=${test.url.imports:jdbc:h2:mem:imports;DATABASE_TO_UPPER=false}"})
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class SebImportTest {
    @Autowired SebImport importer;
    @Autowired EntityManagerFactory factory;
    final ImportSession.Access access = new ImportSession.Access("owner", "first");

    InvoicingPeriod.Scope scope;
    InvoicingPeriod.Scope ecpScope;

    @BeforeAll void catalogue() {
        try (var em = factory.createEntityManager()) {
            em.getTransaction().begin();
            var seb = new TimesheetOwner("Seb", new BigDecimal("0.50"), false);
            var dan = new TimesheetOwner("Dan", new BigDecimal("0.25"), true);
            var dsp = new Client("DSP", true, Client.TicketPolicy.ITEMISED);
            var ecp = new Client("ECP", true, Client.TicketPolicy.OPTIONAL);
            var tda = new Project(dsp, "TDA2", "#123456", null, 0);
            var other = new Project(ecp, "OTHER", "#123456", null, 1);
            for (var entity : List.of(seb, dan, dsp, ecp, tda, other, new Ticket(ecp, "ECP-001"),
                    new Ticket(dsp, "002").describe("Keep", "Original"))) em.persist(entity);
            var range = new InvoicingPeriod(dsp, "Test range", LocalDate.of(2026, 12, 1), LocalDate.of(2027, 3, 31));
            var otherRange = new InvoicingPeriod(ecp, "ECP", range.getStartDate(), range.getEndDate());
            em.persist(range);
            em.persist(otherRange);
            var date = LocalDate.of(2027, 1, 1);
            var a = new WorkingDay(seb, date);
            var b = new WorkingDay(dan, date);
            a.addEntry(other, 1800, null, "ECP");
            b.addEntry(tda, 1800, java.time.LocalTime.NOON, "Dan");
            em.persist(a);
            em.persist(b);
            em.getTransaction().commit();
            scope = range.scope();
            ecpScope = otherRange.scope();
        }
    }

    @Test void decemberTotalsAndRepeatedRowsSurviveReload() {
        var lines = new ArrayList<String>();
        lines.add("07/12/2026\t1389852\tTitle\t2");
        lines.add("07/12/2026\t1389852\tTitle\t6");
        int[] dates = {1, 2, 3, 4, 8, 9, 10, 11, 14};
        for (int i = 0; i < 32; i++) {
            var number = i < 14 ? "1389852" : "SYN-" + i % 9;
            var hours = i == 0 ? "3" : i < 14 ? "2" : i < 19 ? "1" : "2";
            lines.add(dates[i % dates.length] + "/12/2026\t" + number + "\tTitle\t" + hours);
        }
        var source = String.join("\n", lines);
        var review = importer.preview(access, scope, source);
        var plan = review.preview();
        assertThat(plan.errors()).isEmpty();
        assertThat(plan.days()).hasSize(10);
        assertThat(plan.tickets().get("1389852").hours()).isEqualByComparingTo("37");
        assertThat(importer.confirm(access, scope, review, source))
                .isEqualTo(new SebImport.Result(34, 0, 10, new BigDecimal("68.00")));
        assertThat(importer.confirm(access, scope, review, source).added()).isZero();
        assertThat(importer.preview(access, scope, String.join("\n", lines.reversed())).additions()).isEmpty();
        try (var em = factory.createEntityManager()) {
            var day = em.createQuery("select d from WorkingDay d where d.date=:day", WorkingDay.class)
                    .setParameter("day", LocalDate.of(2026, 12, 7)).getSingleResult();
            assertThat(day.getTotalHours()).isEqualByComparingTo("8");
            assertThat(day.getActivities()).hasSize(2).allSatisfy(a -> {
                assertThat(a.getOrigin()).isEqualTo(Activity.Origin.IMPORT);
                assertThat(a.getStartTime()).isNull();
                assertThat(a.getEndTime()).isNull();
                assertThat(a.getExportStatus()).isEqualTo("Ready");
                assertThat(a.numbers()).containsExactly("1389852");
            });
        }
    }

    @Test void blocksGlobalCollision() {
        var preview = importer.preview(access, scope, "01/01/2027\tecp-001\tTitle\t1.5");
        assertThat(preview.preview().errors()).anyMatch(s -> s.contains("ECP-001"));
    }

    @Test void preservesOtherWorkAndBlocksDifferentDays() {
        var row = "01/01/2027\t001\tTitle\t1.5";
        var source = row + "\n" + row + "\n01/01/2027\t002\tChanged\t1";
        var review = importer.preview(access, scope, source);
        assertThat(review.newTickets()).isOne();
        assertThat(review.preview().tickets().get("002").summary()).isEqualTo("Keep");
        assertThat(review.additions()).hasSize(3);
        assertThat(importer.preview(access, scope, source).preview()).isEqualTo(review.preview());
        assertThat(importer.confirm(access, scope, review, source).added()).isEqualTo(3);
        assertThat(importer.preview(access, scope, row).unresolved()).isNotEmpty();
        try (var em = factory.createEntityManager()) {
            em.getTransaction().begin();
            var rows = em.createQuery("select a from Activity a", Activity.class).getResultList().stream()
                    .filter(a -> a.numbers().contains("001")).toList();
            assertThat(rows).hasSize(2);
            rows.getFirst().removeTicket("001");
            em.getTransaction().commit();
        }
        assertThat(importer.preview(access, scope, source).unresolved()).isNotEmpty();
        var date = LocalDate.of(2027, 1, 1);
        var replace = importer.preview(access, scope, row).resolve(date, REPLACE);
        importer.confirm(access, scope, replace, row);
        try (var em = factory.createEntityManager()) {
            var days = em.createQuery("select d from WorkingDay d where d.date=:date", WorkingDay.class)
                    .setParameter("date", date).getResultList();
            assertThat(days).hasSize(2);
            for (var day : days) {
                var notes = day.getActivities().stream().map(Activity::getNotes).toList();
                if (day.getOwner().getName().equals("Dan")) assertThat(notes).containsExactly("Dan");
                else assertThat(notes).containsExactlyInAnyOrder("ECP", "Title");
            }
            assertThat(days.stream().flatMap(d -> d.getActivities().stream()).filter(a -> !a.numbers().isEmpty())).hasSize(1);
        }
    }

    @Test void rejectsChangedTicketsSessionsExpiryAndDifferentInput() {
        var source = "02/01/2027\tABC\tNew\t1";
        var review = importer.preview(access, scope, source);
        assertThatThrownBy(() -> importer.confirm(new ImportSession.Access("owner", "second"), scope, review, source))
                .isInstanceOf(SecurityException.class);
        assertThatThrownBy(() -> importer.confirm(access, scope, review, source + "0")).isInstanceOf(IllegalArgumentException.class);
        assertThatIllegalArgumentException().isThrownBy(() -> importer.preview(access, ecpScope, source));
        assertThatIllegalArgumentException().isThrownBy(() -> importer.confirm(access, ecpScope, review, source));
        var expired = new SebImport.Review(access, Instant.EPOCH, source, review.preview(), Map.of());
        assertThatThrownBy(() -> importer.confirm(access, scope, expired, source)).isInstanceOf(IllegalArgumentException.class);
        String other = source.replace("02/", "03/");
        assertThat(importer.preview(access, scope, source + "\n" + other.replace("New", "Different"))
                .preview().errors()).isNotEmpty();
        importer.confirm(access, scope, importer.preview(access, scope, other), other);
        assertThatThrownBy(() -> importer.confirm(access, scope, review, source)).isInstanceOf(IllegalArgumentException.class);
        assertThat(importer.preview(access, scope, source).additions()).hasSize(1);
    }

    @Test void simultaneousImportsOnlyApplyOnce() throws Exception {
        var source = "04/01/2027\tRACE\tTitle\t1";
        var review = importer.preview(access, scope, source);
        var barrier = new CyclicBarrier(2);
        Callable<Integer> attempt = () -> {
            barrier.await(5, TimeUnit.SECONDS);
            return importer.confirm(access, scope, review, source).added();
        };
        try (var pool = Executors.newFixedThreadPool(2)) {
            var one = pool.submit(attempt);
            var two = pool.submit(attempt);
            assertThat(List.of(one.get(), two.get())).containsExactlyInAnyOrder(0, 1);
        }
    }

    @Test void lateDatabaseFailureRollsBackEntireBatch() {
        try (var em = factory.createEntityManager()) {
            em.getTransaction().begin();
            em.createNativeQuery("ALTER TABLE ACTIVITY ADD CONSTRAINT reject_notes CHECK (NOTES <> 'Fail')").executeUpdate();
            em.getTransaction().commit();
        }
        var original = "05/01/2027\tKEEP\tOriginal\t2";
        importer.confirm(access, scope, importer.preview(access, scope, original), original);
        var source = "05/01/2027\tNEW1\tTitle\t1\n06/01/2027\tNEW2\tFail\t1";
        var review = importer.preview(access, scope, source).resolve(LocalDate.of(2027, 1, 5), REPLACE);
        assertThatThrownBy(() -> importer.confirm(access, scope, review, source)).isInstanceOf(PersistenceException.class);
        assertThat(importer.preview(access, scope, source).preview()).isEqualTo(review.preview());
    }

    @Test void mixesDecisionsAndRechecksEveryDayBeforeSaving() {
        var old = "01/02/2027\tOLD\tOriginal\t1\n02/02/2027\tOLD\tOriginal\t1\n03/02/2027\tOLD\tOriginal\t1";
        importer.confirm(access, scope, importer.preview(access, scope, old), old);
        var source = "01/02/2027\tR\tReplacement\t2\n02/02/2027\tA\tAddition\t3\n03/02/2027\tS\tSkipped\t4\n04/02/2027\tN\tNew\t5";
        var first = LocalDate.of(2027, 2, 1);
        var review = importer.preview(access, scope, source);
        assertThat(review.unresolved()).hasSize(3);
        assertThatIllegalArgumentException().isThrownBy(() -> review.resolve(first.plusDays(3), REPLACE));
        var partial = review.resolve(first, APPEND).resolve(first.plusDays(1), APPEND);
        assertThatIllegalArgumentException().isThrownBy(() -> importer.confirm(access, scope, partial, source));
        var ready = partial.resolve(first, REPLACE).resolve(first.plusDays(2), SKIP);
        assertThat(ready.expires()).isEqualTo(review.expires());
        assertThat(ready.blockedReason()).isNull();
        assertThat(ready.plannedTickets()).containsOnlyKeys("R", "A", "N");
        assertThat(importer.confirm(access, scope, ready, source))
                .isEqualTo(new SebImport.Result(3, 1, 3, new BigDecimal("10.00")));
        assertThatIllegalArgumentException().isThrownBy(() -> importer.confirm(access, scope, ready, source));
        var after = importer.preview(access, scope, source).preview();
        assertThat(after.tickets().get("S").revision()).isNull();
        assertThat(after.days().get(first).existing()).extracting(SebImport.Existing::notes).containsExactly("Replacement");
        assertThat(after.days().get(first.plusDays(1)).existing()).extracting(SebImport.Existing::notes)
                .containsExactlyInAnyOrder("Original", "Addition");
        assertThat(after.days().get(first.plusDays(2)).existing()).extracting(SebImport.Existing::notes).containsExactly("Original");
        assertThat(after.days().get(first.plusDays(3)).status()).isEqualTo(SebImport.Status.MATCHED);
    }

    @Test void staleReplacementCannotEraseAnInterveningAppend() {
        var date = LocalDate.of(2027, 3, 1);
        String old = "01/03/2027\tBASE\tExisting\t1";
        importer.confirm(access, scope, importer.preview(access, scope, old), old);
        String source = "01/03/2027\tCORR\tCorrected\t2";
        var review = importer.preview(access, scope, source);
        var replace = review.resolve(date, REPLACE);
        importer.confirm(access, scope, review.resolve(date, APPEND), source);
        assertThatIllegalArgumentException().isThrownBy(() -> importer.confirm(access, scope, replace, source));
        assertThat(importer.preview(access, scope, source).preview().days().get(date).existing()).hasSize(2);
    }
}
