package com.danhaywood.timesheetapp;

import java.math.BigDecimal;
import java.time.*;
import java.util.concurrent.*;

import org.apache.causeway.applib.clock.VirtualClock;
import org.apache.causeway.applib.services.iactn.InteractionContext;
import org.apache.causeway.applib.services.iactn.InteractionService;
import org.apache.causeway.applib.services.user.UserMemento;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.*;

@ActiveProfiles("demo")
@SpringBootTest(properties = {"timesheet.password=test-only", "eclipselink.session-name=period-test",
        "spring.datasource.url=jdbc:h2:mem:periods;DATABASE_TO_UPPER=false"})
class InvoicingPeriodTest {
    @Autowired InteractionService interactions;
    @Autowired Projects projects;
    @Autowired InvoicingPeriods periods;
    @Autowired WorkingDays days;

    private Client client(String name) {
        return projects.clients().stream().filter(c -> c.getName().equals(name)).findFirst().orElseThrow();
    }

    private InvoicingPeriod period(String name) {
        return periods.invoicingPeriods().stream().filter(p -> p.getLabel().equals(name)).findFirst().orElseThrow();
    }

    @Test void defaultsAndValidation() {
        var clock = VirtualClock.frozenAt(Instant.parse("2028-01-31T23:30:00Z"));
        interactions.run(InteractionContext.ofUserWithSystemDefaults(UserMemento.ofName("owner"))
                .withClock(clock).withTimeZone(ZoneId.of("Europe/Paris")), () -> {
            var first = LocalDate.of(2028, 2, 1);
            var last = first.withDayOfMonth(29);
            assertThat(periods.default2CreateInvoicingPeriod()).isEqualTo(first);
            assertThat(periods.default3CreateInvoicingPeriod()).isEqualTo(last);
            var dsp = client("DSP");
            assertThat(periods.validateCreateInvoicingPeriod(null, "Test", first, last)).contains("client");
            assertThat(periods.validateCreateInvoicingPeriod(dsp, " ", first, last)).contains("label");
            assertThat(periods.validateCreateInvoicingPeriod(dsp, "Test", null, last)).contains("dates");
            assertThat(periods.validateCreateInvoicingPeriod(dsp, "Test", last, first)).contains("End date");
        });
    }

    @Test void checksInclusiveOverlapAndReloadsAmendments() {
        var first = LocalDate.of(2028, 4, 1);
        var last = first.plusDays(10);
        String id = interactions.callAnonymous(() -> {
            var dsp = client("DSP");
            var p = periods.createInvoicingPeriod(dsp, "First", first, last);
            periods.createInvoicingPeriod(client("ECP"), "Other", first, last);
            return p.getUuid();
        });
        interactions.runAnonymous(() -> {
            var dsp = client("DSP");
            for (var range : new int[][]{{0,10}, {10,12}, {-1,0}, {2,4}, {-1,11}}) {
                assertThat(periods.validateCreateInvoicingPeriod(dsp, "Conflict", first.plusDays(range[0]),
                        first.plusDays(range[1]))).contains("First", first.toString(), last.toString());
            }
            periods.createInvoicingPeriod(dsp, "Adjacent", last.plusDays(1), last.plusDays(1));
            periods.createInvoicingPeriod(dsp, "Gap", last.plusDays(4), last.plusDays(6));
        });
        interactions.runAnonymous(() -> {
            var p = period("First");
            assertThat(p.validateAmend("Updated", first, last)).isNull();
            assertThat(p.validateAmend("First", first, last.plusDays(1))).contains("Adjacent");
            assertThat(period("Adjacent").validateAmend("Adjacent", last, last.plusDays(1))).contains("First");
            p.amend("Updated", first, last.minusDays(1));
        });
        interactions.runAnonymous(() -> {
            var updated = period("Updated");
            assertThat(updated.getUuid()).isEqualTo(id);
            assertThat(updated.getEndDate()).isEqualTo(last.minusDays(1));
            assertThat(client("DSP").getInvoicingPeriods()).contains(updated);
        });
    }

    @Test void selectsActivitiesOnceAcrossOwnersAndRecalculatesAfterAmendment() {
        var first = LocalDate.of(2028, 5, 1);
        var last = first.plusDays(2);
        interactions.runAnonymous(() -> {
            var dsp = client("DSP");
            periods.createInvoicingPeriod(dsp, "Coverage", first, last);
            var tda = projects.listAll().stream().filter(p -> p.getName().equals("TDA2")).findFirst().orElseThrow();
            var other = projects.listAll().stream().filter(p -> p.getClient().getName().equals("ECP")).findFirst().orElseThrow();
            var dan = projects.owners().stream().filter(o -> o.getName().equals("Dan")).findFirst().orElseThrow();
            var seb = projects.owners().stream().filter(o -> o.getName().equals("Seb")).findFirst().orElseThrow();
            var day = days.openDay(dan, first);
            day.record(tda, BigDecimal.ONE, null, "first");
            var activity = day.getActivities().getFirst();
            for (var number : new String[]{"ONE", "TWO"})
                activity.addTicket(projects.createTicket(dsp, number), new BigDecimal("0.50"));
            day.record(other, BigDecimal.ONE, null, "other");
            days.openDay(seb, last).record(tda, BigDecimal.ONE, null, "last");
            days.openDay(seb, first.minusDays(1)).record(tda, BigDecimal.ONE, null, "before");
            days.openDay(dan, last.plusDays(1)).record(tda, BigDecimal.ONE, null, "after");
        });
        var original = interactions.callAnonymous(() -> {
            var period = period("Coverage");
            var work = period.getActivities();
            assertThat(work).extracting(Activity::getNotes).containsExactly("first", "last");
            period.amend("Coverage", last, last);
            return work.getFirst().getUuid();
        });
        interactions.runAnonymous(() -> {
            assertThat(period("Coverage").getActivities()).extracting(Activity::getNotes).containsExactly("last");
            assertThat(days.listDays().stream().flatMap(d -> d.getActivities().stream())
                    .filter(a -> a.getUuid().equals(original)).findFirst().orElseThrow().getTickets()).hasSize(2);
        });
    }

    @Test void serializesConcurrentFirstPeriodsAndAmendments() throws Exception {
        var first = LocalDate.of(2028, 7, 1);
        compete(() -> periods.createInvoicingPeriod(client("HAL"), "A", first, first.plusDays(3)),
                () -> periods.createInvoicingPeriod(client("HAL"), "B", first.plusDays(2), first.plusDays(4)));
        interactions.runAnonymous(() -> {
            var client = client("Home");
            periods.createInvoicingPeriod(client, "Left", first, first);
            periods.createInvoicingPeriod(client, "Right", first.plusDays(2), first.plusDays(2));
        });
        compete(() -> period("Left").amend("Left", first, first.plusDays(1)),
                () -> period("Right").amend("Right", first.plusDays(1), first.plusDays(2)));
    }

    private void compete(Runnable left, Runnable right) throws Exception {
        var barrier = new CyclicBarrier(2);
        try (var pool = Executors.newFixedThreadPool(2)) {
            var a = pool.submit(() -> attempt(barrier, left));
            var b = pool.submit(() -> attempt(barrier, right));
            assertThat(java.util.List.of(a.get(15, TimeUnit.SECONDS), b.get(15, TimeUnit.SECONDS)))
                    .containsExactlyInAnyOrder("saved", "conflict");
        }
    }

    private String attempt(CyclicBarrier barrier, Runnable work) throws Exception {
        barrier.await(5, TimeUnit.SECONDS);
        try {
            interactions.runAnonymous(work::run);
            return "saved";
        } catch (IllegalArgumentException conflict) {
            assertThat(conflict).hasMessageContaining("Overlaps");
            return "conflict";
        }
    }
}
