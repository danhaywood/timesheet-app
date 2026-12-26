package com.danhaywood.timesheetapp;

import java.math.BigDecimal;
import java.net.CookieManager;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.regex.Pattern;

import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.OptimisticLockException;
import org.apache.causeway.applib.services.iactn.InteractionService;
import org.apache.causeway.applib.services.iactn.InteractionContext;
import org.apache.causeway.applib.services.user.UserMemento;
import org.apache.causeway.core.metamodel.specloader.SpecificationLoader;
import org.apache.causeway.testing.fixtures.applib.fixturescripts.FixtureScripts;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.*;

@ActiveProfiles("demo")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {"eclipselink.session-name=demo-test", "timesheet.password=fixture-test", "spring.datasource.url=jdbc:h2:mem:demo;DATABASE_TO_UPPER=false"})
class AdministrationTest {
    @Autowired InteractionService interactions;
    @Autowired WorkingDays days;
    @Autowired FixtureScripts scripts;
    @Autowired Projects projects;
    @Autowired EntityManagerFactory factory;
    @Autowired SpecificationLoader metamodel;
    @Value("${local.server.port}") int port;

    @Test void validatesWicketModelAndDevelopmentData() throws java.io.IOException {
        var starters = java.nio.file.Files.readAllLines(java.nio.file.Path.of("../../contract/identity/starters.tsv"))
                .stream().skip(1).toList();
        assertThat(metamodel.getOrAssessValidationResult().getMessages()).isEmpty();
        interactions.runAnonymous(() -> {
            assertThat(projects.owners()).hasSize(3);
            assertThat(owner("Dan").getBookingIncrement()).isEqualByComparingTo("0.25");
            assertThat(owner("Seb").getBookingIncrement()).isEqualByComparingTo("0.50");
            assertThat(owner("Andi").isWholeMinutes()).isTrue();
            assertThat(projects.clients()).hasSize(4);
            assertThat(projects.listAll()).extracting(p -> String.join("\t",
                    p.getClient().getCode(), p.getName(), p.getCode()))
                    .containsExactlyInAnyOrderElementsOf(starters);
            assertThat(projects.listAll()).hasSize(13).extracting(Project::getName)
                    .contains("BA-CM (MAINT)", "BA-CM (ADMIN)");
            assertThat(projects.clients().stream().filter(Client::isIncluded).map(Client::getName))
                    .containsExactlyInAnyOrder("DSP", "HAL", "ECP");
            assertThat(projects.clients().stream().filter(c -> c.getTicketPolicy() == Client.TicketPolicy.ITEMISED)
                    .map(Client::getName)).containsExactly("DSP");
        });
    }

    @Test void ticketPrefixIsClientScopedAndDoesNotRewriteImportedNumbers() {
        interactions.runAnonymous(() -> {
            var dsp = projects.clients().stream().filter(c -> c.getName().equals("DSP")).findFirst().orElseThrow();
            var ecp = projects.clients().stream().filter(c -> c.getName().equals("ECP")).findFirst().orElseThrow();
            assertThat(projects.default2CreateTicket(dsp, null)).isEqualTo("WI#");
            assertThat(projects.hide2CreateTicket(ecp, null)).isTrue();
            assertThat(new Ticket(dsp, "001").getNumber()).isEqualTo("001");
            assertThat(projects.createTicket(dsp, "00732", null).getNumber()).isEqualTo("WI#00732");
            assertThat(projects.validateCreateTicket(dsp, "wi#00732", null)).contains("already has ticket");
            assertThat(projects.validateCreateTicket(dsp, "00732", null)).contains("already has ticket");
            assertThat(ecp.enteredNumber("001")).isEqualTo("001");
            assertThat(projects.validateCreateTicket(dsp, "1".repeat(253))).contains("255");
        });
    }

    @Test void rejectDuplicateTicketNumbersWithinOneClient() {
        interactions.runAnonymous(() -> {
            var tickets = projects.tickets();
            var dsp = tickets.stream().filter(t -> t.getNumber().equals("DEMO-101")).findFirst().orElseThrow().getClient();
            var ecp = tickets.stream().filter(t -> t.getNumber().equals("DEMO-103")).findFirst().orElseThrow().getClient();
            assertThat(projects.validateCreateTicket(ecp, "demo-101")).isNotNull();
            assertThat(projects.validateCreateTicket(dsp, " demo-101 ")).contains("already has ticket DEMO-101");
            assertThatIllegalArgumentException().isThrownBy(() -> projects.createTicket(dsp, "demo-101"));
        });
    }

    @Test void openDayDefaultsToTheOperatorsLocalDate() {
        var clock = org.apache.causeway.applib.clock.VirtualClock.frozenAt(
                java.time.Instant.parse("2026-12-21T23:30:00Z"));
        var operator = InteractionContext.ofUserWithSystemDefaults(UserMemento.ofName("owner"))
                .withClock(clock).withTimeZone(java.time.ZoneId.of("Europe/Paris"));
        interactions.run(operator, () -> {
            assertThat(days.default1OpenDay()).isEqualTo(LocalDate.of(2026, 12, 22));
            assertThat(days.default0OpenDay().getName()).isEqualTo("Dan");
        });
    }

    @Test void navigateByOwnerAndDateWithoutMovingActivities() {
        interactions.runAnonymous(() -> {
            var date = LocalDate.of(2026, 12, 14);
            var dan = days.openDay(owner("Dan"), date);
            var tomorrow = dan.nextDay();
            assertThat(tomorrow.getDate()).isEqualTo(date.plusDays(1));
            assertThat(tomorrow.getActivities()).isEmpty();
            assertThat(tomorrow.previousDay().getUuid()).isEqualTo(dan.getUuid());
            assertThat(dan.changeDay(date.plusDays(1)).getUuid()).isEqualTo(tomorrow.getUuid());
            var seb = dan.changeOwner(owner("Seb"));
            assertThat(seb.getDate()).isEqualTo(date);
            assertThat(seb.getTotalHours()).isEqualByComparingTo("1.50");
            assertThat(dan.getTotalHours()).isEqualByComparingTo("0.75");
        });
    }

    @Test void rerunningDemoLeavesExistingDaysIntact() {
        scripts.run(new TimesheetDemo());
        interactions.runAnonymous(() -> {
            var sample = days.listDays().stream().filter(day -> day.getDate().equals(LocalDate.of(2026, 12, 14))).toList();
            assertThat(sample).hasSize(3);
            assertThat(sample).extracting(day -> day.getOwner().getName()).containsExactly("Andi", "Dan", "Seb");
            assertThat(sample).extracting(WorkingDay::getTotalHours)
                    .containsExactly(new BigDecimal("3.58"), new BigDecimal("0.75"), new BigDecimal("1.50"));
            assertThat(sample).allSatisfy(day -> {
                var entry = day.getActivities().getFirst();
                assertThat(entry.numbers()).hasSize(1);
                assertThat(entry.numbers()).hasSize(1);
                assertThat(entry.getExportStatus()).isEqualTo("Ready");
            });
        });
    }

    private TimesheetOwner owner(String name) {
        return projects.owners().stream().filter(o -> name.equals(o.getName())).findFirst().orElseThrow();
    }

    @Test void explicitCodesAreIndependentOfLabels() {
        interactions.runAnonymous(() -> {
            var client = new Client("Example Ltd", true, Client.TicketPolicy.OPTIONAL, " ex ");
            var project = new Project(client, "Analysis", "#4772E8", null, 0, " an ");
            client.rename("Example PLC");
            project.edit("Analysis phase", "#4772E8", null);
            assertThat(client.getCode()).isEqualTo("EX");
            assertThat(project.getCode()).isEqualTo("AN");
        });
    }

    @Test void newActivityExcludesConcurrentTicketDeletion() {
        var number = "LOCK-24";
        interactions.runAnonymous(() -> projects.createTicket(projects.listAll().getFirst().getClient(), number));
        interactions.runAnonymous(() -> {
            var ticket = projects.tickets().stream().filter(t -> number.equals(t.getNumber())).findFirst().orElseThrow();
            var day = days.openDay(owner("Dan"), LocalDate.of(2029, 2, 14));
            day.addEntry(projects.listAll().getFirst(), 3600, LocalTime.NOON, null).addTicket(ticket);
            try (var competing = factory.createEntityManager()) {
                competing.getTransaction().begin();
                competing.createNativeQuery("SET LOCK_TIMEOUT 250").executeUpdate();
                var stale = competing.createQuery("select t from Ticket t where t.number=:number", Ticket.class)
                        .setParameter("number", number).getSingleResult();
                assertThatThrownBy(() -> competing.lock(stale, jakarta.persistence.LockModeType.PESSIMISTIC_WRITE))
                        .isInstanceOf(jakarta.persistence.PersistenceException.class);
                competing.getTransaction().rollback();
            }
        });
    }

    @Test void deletedTicketCannotBeAttachedFromAnEarlierSelection() {
        var stale = interactions.callAnonymous(() ->
                projects.createTicket(projects.listAll().getFirst().getClient(), "GONE-24"));
        interactions.runAnonymous(() -> projects.deleteTicket(projects.tickets().stream()
                .filter(t -> stale.getUuid().equals(t.getUuid())).findFirst().orElseThrow()));
        try (var em = factory.createEntityManager()) {
            assertThat(em.createNativeQuery("SELECT generation FROM catalogue_deletion WHERE business_key='GONE-24'")
                    .getSingleResult()).isEqualTo(stale.getUuid());
        }
        interactions.runAnonymous(() -> {
            var day = days.openDay(owner("Dan"), LocalDate.of(2029, 2, 15));
            var entry = day.addEntry(projects.listAll().getFirst(), 3600, LocalTime.NOON, null);
            assertThatIllegalArgumentException().isThrownBy(() -> entry.addTicket(stale))
                    .withMessage("Ticket no longer exists");
            assertThat(entry.numbers()).isEmpty();
        });
    }

    @Test void attachmentAfterDeletionCheckStillProtectsTicket() {
        var id = interactions.callAnonymous(() ->
                projects.createTicket(projects.listAll().getFirst().getClient(), "RACE-24").getUuid());
        try (var em = factory.createEntityManager()) {
            em.getTransaction().begin();
            var ticket = em.createQuery("select t from Ticket t where t.uuid=:id", Ticket.class)
                    .setParameter("id", id).getSingleResult();
            assertThat(ticket.getNumber()).isEqualTo("RACE-24");
            interactions.runAnonymous(() -> {
                var project = projects.listAll().getFirst();
                var day = days.openDay(owner("Dan"), LocalDate.of(2029, 2, 12));
                day.record(project, BigDecimal.ONE, LocalTime.NOON, null);
                day.getActivities().getFirst().addTicket(projects.tickets().stream()
                        .filter(t -> id.equals(t.getUuid())).findFirst().orElseThrow());
            });
            interactions.runAnonymous(() -> assertThatIllegalArgumentException().isThrownBy(() ->
                    projects.deleteTicket(projects.tickets().stream().filter(t -> id.equals(t.getUuid())).findFirst().orElseThrow())));
            em.getTransaction().rollback();
        }
        interactions.runAnonymous(() -> {
            var ticket = projects.tickets().stream().filter(t -> id.equals(t.getUuid())).findFirst().orElseThrow();
            assertThat(projects.validateDeleteTicket(ticket)).isNotNull();
        });
    }

    @Test void deletionUsesWholeTokens() {
        interactions.runAnonymous(() -> {
            var project = projects.listAll().getFirst();
            var shortNumber = projects.createTicket(project.getClient(), "EXACT-1");
            var longNumber = projects.createTicket(project.getClient(), "EXACT-10");
            var day = days.openDay(owner("Dan"), LocalDate.of(2029, 2, 13));
            day.record(project, BigDecimal.ONE, LocalTime.NOON, null);
            day.getActivities().getFirst().addTicket(longNumber);
            projects.deleteTicket(shortNumber);
            assertThat(day.getActivities().getFirst().getTicketNumbers()).isEqualTo("EXACT-10");
        });
    }

    @Test void reloadsMembershipAndMovesNumbers() {
        var date = LocalDate.of(2026, 12, 21);
        interactions.runAnonymous(() -> {
            var p = projects.listAll().getFirst();
            days.openDay(owner("Seb"), date).record(p, new BigDecimal("2.50"), null, null);
            var day = days.openDay(owner("Dan"), date);
            day.record(p, BigDecimal.ONE, LocalTime.NOON, "Analysis");
            day.record(p, BigDecimal.ONE, LocalTime.of(13, 0), null);
            var ticket = projects.createTicket(p.getClient(), "WI#001");
            day.getActivities().getFirst().addTicket(ticket);
        });
        long revision = interactions.callAnonymous(() -> {
            var day = days.openDay(owner("Dan"), date);
            assertThat(day.getTotalHours()).isEqualByComparingTo("2");
            assertThat(days.openDay(owner("Seb"), date).getTotalHours()).isEqualByComparingTo("2.50");
            var link = day.getActivities().getFirst().numbers().getFirst();
            long version = day.version();
            day.getActivities().getFirst().moveTicket(link, day.getActivities().getLast());
            return version;
        });
        interactions.runAnonymous(() -> {
            var day = days.openDay(owner("Dan"), date);
            assertThat(day.version()).isGreaterThan(revision);
            assertThat(day.getActivities().getFirst().numbers()).isEmpty();
            var last = day.getActivities().getLast();
            assertThat(last.getExportStatus()).isEqualTo("Ready");
            var moved = last.numbers().getFirst();
            assertThat(moved).isEqualTo("WI#001");
            assertThatIllegalArgumentException().isThrownBy(() -> projects.deleteTicket(projects.tickets().stream()
                    .filter(t -> moved.equals(t.getNumber())).findFirst().orElseThrow()));
            last.remove();
        });
        interactions.runAnonymous(() -> {
            var day = days.openDay(owner("Dan"), date);
            assertThat(day.getActivities()).hasSize(1);
            assertThat(days.listDays().stream().filter(d -> d.getDate().equals(date))).hasSize(2);
        });
    }

    @Test void operatorRecordsAndCorrectsOwnerBookingsAcrossTransactions() {
        var operator = InteractionContext.ofUserWithSystemDefaults(UserMemento.ofName("owner"));
        var date = LocalDate.of(2026, 4, 29);
        var start = LocalTime.of(5, 55);
        var end = LocalTime.of(9, 30);
        interactions.run(operator, () -> {
            var dsp = projects.listAll().stream().filter(p -> p.getName().equals("TDA1")).findFirst().orElseThrow();
            var ecp = projects.listAll().stream().filter(p -> p.getName().equals("BA-CM (MAINT)")).findFirst().orElseThrow();
            var dan = days.openDay(owner("Dan"), date);
            assertThat(dan.hideRecordMinutes()).isTrue();
            dan.record(dsp, new BigDecimal("0.75"), LocalTime.of(9, 0), null);
            var seb = days.openDay(owner("Seb"), date);
            var ticket = projects.createTicket(dsp.getClient(), "1389852");
            for (var hours : new String[]{"2.00", "6.00"}) {
                var amount = new BigDecimal(hours);
                seb.record(dsp, amount, null, null);
                var row = seb.getActivities().getLast();
                assertThat(row.getExportStatus()).isEqualTo("Missing work item");
                row.addTicket(ticket);
            }
            var andi = days.openDay(owner("Andi"), date);
            assertThat(andi.hideRecord()).isTrue();
            assertThat(andi.hideRecordMinutes()).isFalse();
            andi.recordMinutes(ecp, start, end, null, "Original");
            var entry = andi.getActivities().getFirst();
            assertThat(entry.getExportStatus()).isEqualTo("Ready");
            entry.addTicket(projects.createTicket(ecp.getClient(), "ECP-1"));
        });
        long version = interactions.call(operator, () -> {
            var dan = days.openDay(owner("Dan"), date).getActivities().getFirst();
            assertThat(dan.getEndTime()).isEqualTo("09:45");
            var seb = days.openDay(owner("Seb"), date);
            assertThat(seb.getTotalHours()).isEqualByComparingTo("8.00");
            assertThat(seb.getActivities()).hasSize(2).allSatisfy(a -> {
                assertThat(a.getStartTime()).isNull();
                assertThat(a.getExportStatus()).isEqualTo("Ready");
                assertThat(a.numbers()).hasSize(1);
            });
            var andi = days.openDay(owner("Andi"), date);
            var entry = andi.getActivities().getFirst();
            assertThat(entry.hideCorrect()).isTrue();
            assertThat(entry.hideCorrectMinutes()).isFalse();
            entry.correctMinutes(entry.default0CorrectMinutes(), entry.default1CorrectMinutes(),
                    entry.default2CorrectMinutes(), "Updated");
            return andi.version();
        });
        interactions.run(operator, () -> {
            var andi = days.openDay(owner("Andi"), date);
            assertThat(andi.version()).isGreaterThan(version);
            var entry = andi.getActivities().getFirst();
            assertThat(entry.getNotes()).isEqualTo("Updated");
            assertThat(entry.getStartTime()).isEqualTo(start);
            assertThat(entry.getEndTime()).isEqualTo("09:30");
            assertThat(entry.durationSeconds()).isEqualTo(215 * 60);
            assertThat(entry.getHours()).isEqualByComparingTo("3.58");
            assertThat(entry.numbers()).containsExactly("ECP-1");
        });
    }

    @Test void retainsReplicatedClashAndProvenanceAcrossTransactions() {
        var date = LocalDate.of(2031, 6, 9);
        var id = java.util.UUID.randomUUID();
        interactions.runAnonymous(() -> {
            var day = days.openDay(owner("Dan"), date);
            var project = projects.listAll().stream().filter(p -> p.getCode().equals("TDA1")).findFirst().orElseThrow();
            day.record(project, BigDecimal.ONE, LocalTime.of(9, 30), "Web");
            day.replicate(project, 3600, LocalTime.of(9, 0), "Phone", id, Activity.Origin.ANDROID);
        });
        interactions.runAnonymous(() -> {
            var day = days.openDay(owner("Dan"), date);
            assertThat(DayReport.preview(day, a -> true).excessSeconds()).isEqualTo(1800);
            var phone = day.getActivities().getFirst();
            assertThat(phone.getUuid()).isEqualTo(id.toString());
            phone.correct(new BigDecimal("0.50"), phone.getStartTime(), "Corrected on web");
        });
        interactions.runAnonymous(() -> {
            var day = days.openDay(owner("Dan"), date);
            assertThat(day.getActivities()).extracting(Activity::getOrigin)
                    .containsExactly(Activity.Origin.ANDROID, Activity.Origin.WEB);
            var report = DayReport.preview(day, a -> true);
            assertThat(report.overlapping()).isEmpty();
            assertThat(report.missingAllocation()).contains(id.toString());
        });
    }

    @Test void conflictingInsertsCannotBothCommit() {
        var date = LocalDate.of(2026, 12, 22);
        String id = interactions.callAnonymous(() -> days.openDay(owner("Dan"), date).getUuid());
        try (var first = factory.createEntityManager(); var second = factory.createEntityManager()) {
            first.getTransaction().begin();
            second.getTransaction().begin();
            for (var em : java.util.List.of(first, second)) {
                var day = em.createQuery("select d from WorkingDay d where d.uuid = :id", WorkingDay.class)
                        .setParameter("id", id).getSingleResult();
                var project = em.createQuery("select p from Project p where p.name = 'TDA1'", Project.class)
                        .getSingleResult();
                day.record(project, BigDecimal.ONE, LocalTime.NOON, null);
            }
            first.getTransaction().commit();
            assertThatThrownBy(() -> second.getTransaction().commit())
                    .hasCauseInstanceOf(OptimisticLockException.class);
        }
        interactions.runAnonymous(() -> assertThat(days.openDay(owner("Dan"), date).getActivities()).hasSize(1));
    }

    @Test void onlyOwnerDeletionCanRemoveRelatedBookings() {
        var date = LocalDate.of(2027, 4, 1);
        interactions.runAnonymous(() -> {
            var joe = projects.createOwner(" Joe ", new BigDecimal("0.25"), true);
            assertThat(projects.validateCreateOwner(" jOE ", null, true)).contains("already exists");
            assertThatThrownBy(() -> projects.createOwner("JOE", null, true)).isInstanceOf(IllegalArgumentException.class);
            assertThat(TimesheetOwner.preferred(projects.owners(), "owner").getName()).isEqualTo("Dan");
            var shared = projects.tickets().stream().filter(t -> t.getNumber().equals("DEMO-101")).findFirst().orElseThrow();
            var temporary = projects.create(shared.getClient(), "TEMPORARY", "#112233", null);
            var keep = projects.listAll().stream().filter(p -> p.getName().equals("TDA1")).findFirst().orElseThrow();
            var day = days.openDay(joe, date);
            day.record(temporary, BigDecimal.ONE, LocalTime.NOON, "Line one\nLine two");
            day.record(keep, BigDecimal.ONE, LocalTime.of(13, 0), null);
            day.getActivities().forEach(a -> a.addTicket(shared));
        });
        interactions.runAnonymous(() -> {
            var joe = owner("Joe");
            assertThat(joe.validateAssignLogin("owner")).contains("already assigned");
            var project = projects.listAll().stream().filter(p -> p.getName().equals("TEMPORARY")).findFirst().orElseThrow();
            assertThat(joe.hide0Delete()).isFalse();
            assertThat(project.disableDelete()).contains("Deactivate");
            assertThatThrownBy(() -> joe.delete(false)).isInstanceOf(IllegalArgumentException.class);
            assertThatIllegalArgumentException().isThrownBy(project::delete).withMessageContaining("Deactivate");
            project.toggleActive();
        });
        interactions.runAnonymous(() -> {
            var joe = owner("Joe");
            var entries = days.openDay(joe, date).getActivities();
            assertThat(entries).extracting(a -> a.getProject().getName()).containsExactly("TEMPORARY", "TDA1");
            assertThat(entries).allSatisfy(a -> assertThat(a.numbers()).containsExactly("DEMO-101"));
            var project = projects.listAll().stream().filter(p -> p.getName().equals("TEMPORARY")).findFirst().orElseThrow();
            assertThat(project.isActive()).isFalse();
            assertThatIllegalArgumentException().isThrownBy(project::delete);
            project.toggleActive();
            assertThat(project.isActive()).isTrue();
            joe.delete(true);
        });
        interactions.runAnonymous(() -> {
            assertThat(days.listDays()).extracting(WorkingDay::getDate).doesNotContain(date);
            assertThat(projects.owners()).extracting(TimesheetOwner::getName).doesNotContain("Joe");
            assertThat(projects.tickets()).extracting(Ticket::getNumber).contains("DEMO-101");
            projects.listAll().stream().filter(p -> p.getName().equals("TEMPORARY")).findFirst().orElseThrow().delete();
            projects.createOwner("Joe", null, true);
            projects.create(projects.clients().getFirst(), "UNUSED", "#112233", null);
        });
        interactions.runAnonymous(() -> {
            var joe = owner("Joe");
            var unused = projects.listAll().stream().filter(p -> p.getName().equals("UNUSED")).findFirst().orElseThrow();
            assertThat(joe.hide0Delete()).isTrue();
            assertThat(unused.disableDelete()).isNull();
            joe.delete(false);
            unused.delete();
        });
    }

    private Client client(String code) {
        return projects.clients().stream().filter(c -> c.getCode().equals(code)).findFirst().orElseThrow();
    }

    private long markers(String generation) {
        try (var em = factory.createEntityManager()) {
            return ((Number) em.createNativeQuery("select count(*) from catalogue_deletion where generation=?")
                    .setParameter(1, generation).getSingleResult()).longValue();
        }
    }

    @Test void clientActionsCheckOwnershipAndGeneration() {
        interactions.runAnonymous(() -> {
            var dsp = client("DSP");
            assertThat(dsp.createProject("Client test", dsp.default1CreateProject(), "Alias", "WK26")).isSameAs(dsp);
            assertThat(dsp.createTicket("120026")).isSameAs(dsp);
        });
        var stale = interactions.callAnonymous(() -> {
            var dsp = client("DSP");
            var ecp = client("ECP");
            var project = dsp.getProjects().stream().filter(p -> p.getCode().equals("WK26")).findFirst().orElseThrow();
            var ticket = dsp.getTickets().stream().filter(t -> t.getNumber().equals("WI#120026")).findFirst().orElseThrow();
            assertThat(ecp.choices0DeleteProject()).doesNotContain(project);
            assertThat(ecp.choices0DeleteTicket()).doesNotContain(ticket);
            assertThatIllegalArgumentException().isThrownBy(() -> ecp.deleteProject(project));
            assertThatIllegalArgumentException().isThrownBy(() -> ecp.deleteTicket(ticket));
            assertThat(dsp.validateDeleteTicket(ticket)).isNull();
            project.toggleActive();
            return ticket;
        });
        assertThat(markers(stale.getUuid())).isZero();
        var generation = interactions.callAnonymous(() -> {
            var dsp = client("DSP");
            var project = dsp.choices0DeleteProject().stream().filter(p -> p.getCode().equals("WK26")).findFirst().orElseThrow();
            assertThat(project.isActive()).isFalse();
            dsp.deleteProject(project);
            dsp.deleteTicket(stale);
            return project.getUuid();
        });
        assertThat(markers(generation)).isOne();
        assertThat(markers(stale.getUuid())).isOne();
        interactions.runAnonymous(() -> {
            var dsp = client("DSP");
            assertThat(dsp.validateCreateProject("Replacement", "#123456", null, "WK26")).contains("reserved");
            assertThat(dsp.getProjects()).extracting(Project::getCode).doesNotContain("WK26");
            assertThat(dsp.getTickets()).extracting(Ticket::getNumber).doesNotContain("WI#120026");
            dsp.createTicket("120026");
        });
        interactions.runAnonymous(() -> {
            var dsp = client("DSP");
            assertThatIllegalArgumentException().isThrownBy(() -> dsp.deleteTicket(stale));
            var replacement = dsp.getTickets().stream().filter(t -> t.getNumber().equals("WI#120026")).findFirst().orElseThrow();
            assertThat(replacement.getUuid()).isNotEqualTo(stale.getUuid());
            dsp.deleteTicket(replacement);
        });
    }

    @Test void bookingAfterSelectionPreventsBothClientDeletions() {
        var selected = interactions.callAnonymous(() -> {
            var dsp = client("DSP");
            dsp.createProject("RACE26", "#123456", null, null);
            dsp.createTicket("RACE26");
            return dsp.getProjects().stream().filter(p -> p.getCode().equals("RACE26")).findFirst().orElseThrow();
        });
        var date = LocalDate.of(2025, 11, 26);
        var linked = interactions.callAnonymous(() -> {
            var dsp = client("DSP");
            var project = dsp.getProjects().stream().filter(p -> p.getCode().equals("RACE26")).findFirst().orElseThrow();
            var ticket = dsp.getTickets().stream().filter(t -> t.getNumber().equals("RACE26")).findFirst().orElseThrow();
            assertThat(dsp.validateDeleteProject(project)).isNull();
            assertThat(dsp.validateDeleteTicket(ticket)).isNull();
            days.openDay(owner("Seb"), date).addEntry(project, 3600, null, "History").addTicket(ticket);
            return ticket;
        });
        interactions.runAnonymous(() -> {
            var dsp = client("DSP");
            assertThatIllegalArgumentException().isThrownBy(() -> dsp.deleteProject(selected)).withMessageContaining("Deactivate");
            assertThatIllegalArgumentException().isThrownBy(() -> dsp.deleteTicket(linked)).withMessageContaining("linked");
            assertThat(dsp.reserved("RACE26")).isFalse();
        });
        assertThat(markers(selected.getUuid())).isZero();
        assertThat(markers(linked.getUuid())).isZero();
        interactions.runAnonymous(() -> {
            var entry = days.openDay(owner("Seb"), date).getActivities().getFirst();
            assertThat(entry.getProject().getUuid()).isEqualTo(selected.getUuid());
            assertThat(entry.numbers()).containsExactly("RACE26");
            entry.remove();
        });
        interactions.runAnonymous(() -> client("DSP").deleteProject(selected).deleteTicket(linked));
    }

    @Test void onlyAuthenticatedOperatorCanReachMenus() throws Exception {
        try (var browser = HttpClient.newBuilder().cookieHandler(new CookieManager())
                .followRedirects(HttpClient.Redirect.NORMAL).build()) {
            var page = browser.send(HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/wicket/"))
                    .build(), HttpResponse.BodyHandlers.ofString());
            assertThat(page.body()).contains("signInForm").doesNotContain("Open Day", "Create Ticket");
            var action = Pattern.compile("<form[^>]+action=\"([^\"]+)").matcher(page.body());
            var zone = Pattern.compile("value=\"([0-9]+)\">Europe/London").matcher(page.body());
            assertThat(action.find()).isTrue();
            assertThat(zone.find()).isTrue();
            var request = HttpRequest.newBuilder(page.uri().resolve(action.group(1)))
                    .header("Referer", page.uri().toString())
                    .header("Content-Type", "application/x-www-form-urlencoded")
                    .POST(HttpRequest.BodyPublishers.ofString("username=owner&password=fixture-test&timezone=" + zone.group(1)));
            var home = browser.send(request.build(), HttpResponse.BodyHandlers.ofString());
            assertThat(home.body()).containsOnlyOnce("Delete Ticket").doesNotContain(">Other<", "Catalogue", "Create Minute Owner", "Submit…", ">Week<")
                    .containsSubsequence("Owners", "Create Owner", "Clients, Projects &amp; Tickets",
                            "Clients", "Create Client", "Projects", "Create Project", "Tickets", "Create Ticket", "Delete Ticket",
                            "Activities", "Invoicing Periods", "Create Invoicing Period", "Open Day", "List Days",
                            "Me", "Configuration", "Logout");
        }
    }
}
