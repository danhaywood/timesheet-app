package com.danhaywood.timesheetapp;

import java.math.BigDecimal;
import java.time.*;
import java.util.concurrent.*;

import org.apache.causeway.applib.clock.VirtualClock;
import org.apache.causeway.applib.services.bookmark.BookmarkService;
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
    @Autowired BookmarkService bookmarks;
    @Autowired Projects projects;
    @Autowired InvoicingPeriods periods;
    @Autowired WorkingDays days;
    @Autowired SebImport importer;
    private final ImportSession.Access operator = new ImportSession.Access("owner", "period-test");

    private Client client(String name) {
        return projects.clients().stream().filter(c -> c.getName().equals(name)).findFirst().orElseThrow();
    }

    private InvoicingPeriod period(String name) {
        return periods.invoicingPeriods().stream().filter(p -> p.getLabel().equals(name)).findFirst().orElseThrow();
    }

    @Test void navigatesExistingPeriodsAcrossGapsWithoutReassigningWork() {
        interactions.runAnonymous(() -> {
            var a = projects.createClient("AAA", true, Client.TicketPolicy.OPTIONAL);
            projects.createClient("AAB", true, Client.TicketPolicy.OPTIONAL);
            var c = projects.createClient("AAC", true, Client.TicketPolicy.OPTIONAL);
            var date = LocalDate.of(2029, 1, 10);
            periods.createInvoicingPeriod(a, date.minusDays(6), date.minusDays(2), "First week");
            periods.createInvoicingPeriod(a, date.plusDays(2), date.plusDays(8), "Second week");
            periods.createInvoicingPeriod(c, date, date, "Gap");
        });
        interactions.runAnonymous(() -> {
            var first = period("First week");
            var second = period("Second week");
            var gap = period("Gap");
            var before = periods.invoicingPeriods().stream().map(InvoicingPeriod::scope).toList();
            assertThat(first.choices0ChangePeriod()).containsExactly(second, first);
            assertThat(first.disablePreviousPeriod()).isNotBlank();
            assertThat(first.disableNextPeriod()).isNull();
            assertThat(first.nextPeriod()).isSameAs(second);
            assertThat(second.previousPeriod()).isSameAs(first);
            assertThat(second.disableNextPeriod()).isNotBlank();
            assertThatIllegalStateException().isThrownBy(first::previousPeriod);
            assertThatIllegalStateException().isThrownBy(second::nextPeriod);
            assertThat(first.changePeriod(second)).isSameAs(second);
            assertThatIllegalArgumentException().isThrownBy(() -> first.changePeriod(gap));
            assertThat(first.choices0ChangeClient()).extracting(Client::getName).doesNotContain("AAB");
            assertThat(first.disablePreviousClient()).isNotBlank();
            assertThat(first.nextClient()).isSameAs(gap);
            assertThat(gap.previousClient()).isSameAs(first);
            assertThatIllegalArgumentException().isThrownBy(() -> first.changeClient(client("AAB")));
            assertThat(periods.invoicingPeriods().stream().map(InvoicingPeriod::scope)).containsExactlyElementsOf(before);
        });
    }

    @Test void extendsOnlyTheOuterMonthBoundariesAndReusesExistingPeriodsAcrossGaps() {
        interactions.runAnonymous(() -> {
            var client = projects.createClient("Monthly", true, Client.TicketPolicy.OPTIONAL);
            periods.createInvoicingPeriod(client, LocalDate.of(2028, 3, 1), LocalDate.of(2028, 3, 11), "March start");
            periods.createInvoicingPeriod(client, LocalDate.of(2028, 12, 12), LocalDate.of(2028, 12, 31), "December end");
        });
        interactions.runAnonymous(() -> {
            var start = period("March start");
            var end = period("December end");
            assertThat(start.disablePreviousPeriod()).isNull();
            assertThat(end.disableNextPeriod()).isNull();
            assertThat(start.nextPeriod()).isSameAs(end);
            assertThat(end.previousPeriod()).isSameAs(start);
            assertThat(start.choices0ChangePeriod()).hasSize(2);
            var february = start.previousPeriod();
            assertThat(february.getLabel()).isEqualTo("February 2028");
            assertThat(february.getStartDate()).isEqualTo("2028-02-01");
            assertThat(february.getEndDate()).isEqualTo("2028-02-29");
            var january = end.nextPeriod();
            assertThat(january.getLabel()).isEqualTo("January 2029");
            assertThat(january.getStartDate()).isEqualTo("2029-01-01");
            assertThat(january.getEndDate()).isEqualTo("2029-01-31");
        });
        interactions.runAnonymous(() -> {
            assertThat(period("March start").previousPeriod()).isSameAs(period("February 2028"));
            assertThat(period("December end").nextPeriod()).isSameAs(period("January 2029"));
            assertThat(periods.forClient(client("Monthly"))).hasSize(4);
        });
    }

    @Test void switchesBetweenSplitAndMonthlyPeriodsUsingTheStartDate() {
        interactions.runAnonymous(() -> {
            var first = period("December 2026 Part 1");
            var second = period("December 2026 Part 2");
            var monthly = period("December 2026");
            assertThat(first.nextPeriod()).isSameAs(second);
            assertThat(second.nextClient()).isSameAs(monthly);
            assertThat(second.changeClient(monthly.getClient())).isSameAs(monthly);
            assertThat(monthly.previousClient()).isSameAs(first);
        });
    }

    @Test void workingDayLinksFollowClientsActivitiesAndPeriodAmendments() {
        var date = LocalDate.of(2030, 4, 15);
        interactions.runAnonymous(() -> {
            periods.createInvoicingPeriod(client("DSP"), date.minusDays(1), date, "DSP April");
            periods.createInvoicingPeriod(client("ECP"), date, date.plusDays(1), "ECP April");
        });
        interactions.runAnonymous(() -> {
            var dan = projects.owners().stream().filter(o -> o.getName().equals("Dan")).findFirst().orElseThrow();
            var day = days.openDay(dan, date);
            assertThat(day.getInvoicingPeriods()).isEmpty();
            assertThat(day.hideInvoicingPeriod()).isTrue();
            assertThat(day.hideInvoicingPeriods()).isTrue();

            var dsp = projects.listAll().stream().filter(p -> p.getName().equals("TDA2")).findFirst().orElseThrow();
            var ecp = projects.listAll().stream().filter(p -> p.getClient().getName().equals("ECP")).findFirst().orElseThrow();
            day.record(dsp, BigDecimal.ONE, java.time.LocalTime.of(6, 0), "First");
            day.record(dsp, BigDecimal.ONE, java.time.LocalTime.of(7, 0), "Second");
            assertThat(day.getInvoicingPeriod()).isSameAs(period("DSP April"));
            assertThat(day.hideInvoicingPeriod()).isFalse();
            assertThat(day.hideInvoicingPeriods()).isTrue();

            day.record(ecp, BigDecimal.ONE, java.time.LocalTime.of(8, 0), "Other client");
            assertThat(day.getInvoicingPeriods()).extracting(InvoicingPeriod::getLabel)
                    .containsExactly("DSP April", "ECP April");
            assertThat(day.hideInvoicingPeriod()).isTrue();
            assertThat(day.hideInvoicingPeriods()).isFalse();
            period("DSP April").amend("DSP April", date.minusDays(1), date.minusDays(1));
            assertThat(day.getInvoicingPeriod()).isSameAs(period("ECP April"));
            day.getActivities().stream().filter(a -> a.getProject().equals(ecp)).findFirst().orElseThrow().remove();
            assertThat(day.getInvoicingPeriods()).isEmpty();
        });
    }

    @Test void defaultsAndValidation() {
        var clock = VirtualClock.frozenAt(Instant.parse("2028-01-31T23:30:00Z"));
        interactions.run(InteractionContext.ofUserWithSystemDefaults(UserMemento.ofName("owner"))
                .withClock(clock).withTimeZone(ZoneId.of("Europe/Paris")), () -> {
            var first = LocalDate.of(2028, 2, 1);
            var last = first.withDayOfMonth(29);
            var dsp = client("DSP");
            assertThat(periods.default1CreateInvoicingPeriod()).isEqualTo(first);
            assertThat(periods.default2CreateInvoicingPeriod(dsp, first)).isEqualTo(last);
            assertThat(periods.default3CreateInvoicingPeriod(dsp, first, last)).isEqualTo("February 2028");
            assertThat(dsp.default0CreateInvoicingPeriod()).isEqualTo(first);
            var custom = LocalDate.of(2026, 4, 12);
            assertThat(dsp.default1CreateInvoicingPeriod(custom)).isEqualTo("2026-04-30");
            assertThat(dsp.default2CreateInvoicingPeriod(custom, custom.plusMonths(1))).isEqualTo("April 2026");
            assertThat(dsp.default1CreateInvoicingPeriod(null)).isNull();
            assertThat(dsp.default2CreateInvoicingPeriod(null, null)).isNull();
            assertThat(periods.validateCreateInvoicingPeriod(null, first, last, "Test")).contains("client");
            assertThat(periods.validateCreateInvoicingPeriod(dsp, first, last, " ")).contains("label");
            assertThat(periods.validateCreateInvoicingPeriod(dsp, null, last, "Test")).contains("dates");
            assertThat(periods.validateCreateInvoicingPeriod(dsp, last, first, "Test")).contains("End date");
        });
    }

    @Test void createsFromTheClientCollectionAndChecksOverlapAgainstMenuPeriods() {
        var first = LocalDate.of(2032, 4, 1);
        var last = first.plusDays(29);
        interactions.runAnonymous(() -> {
            periods.createInvoicingPeriod(client("DSP"), first, last, "April DSP");
            periods.createInvoicingPeriod(client("ECP"), first.minusMonths(1), first.minusDays(1), "March ECP");
        });
        var id = interactions.callAnonymous(() -> {
            var ecp = client("ECP");
            assertThat(ecp.validateCreateInvoicingPeriod(first.minusDays(1), last, "April")).contains("March ECP");
            assertThat(ecp.validateCreateInvoicingPeriod(first, last, "April")).isNull();
            return ecp.createInvoicingPeriod(first, last, "April").getUuid();
        });
        interactions.runAnonymous(() -> {
            var created = client("ECP").getInvoicingPeriods().stream()
                    .filter(p -> p.getUuid().equals(id)).findFirst().orElseThrow();
            assertThat(created.getLabel()).isEqualTo("April");
            assertThat(created.getStartDate()).isEqualTo(first);
            assertThat(created.getEndDate()).isEqualTo(last);
        });
    }

    @Test void checksInclusiveOverlapAndReloadsAmendments() {
        var first = LocalDate.of(2028, 4, 1);
        var last = first.plusDays(10);
        String id = interactions.callAnonymous(() -> {
            var dsp = client("DSP");
            var p = periods.createInvoicingPeriod(dsp, first, last, "First");
            periods.createInvoicingPeriod(client("ECP"), first, last, "Other");
            return p.getUuid();
        });
        interactions.runAnonymous(() -> {
            var dsp = client("DSP");
            for (var range : new int[][]{{0,10}, {10,12}, {-1,0}, {2,4}, {-1,11}}) {
                assertThat(periods.validateCreateInvoicingPeriod(dsp, first.plusDays(range[0]),
                        first.plusDays(range[1]), "Conflict")).contains("First", first.toString(), last.toString());
            }
            periods.createInvoicingPeriod(dsp, last.plusDays(1), last.plusDays(1), "Adjacent");
            periods.createInvoicingPeriod(dsp, last.plusDays(4), last.plusDays(6), "Gap");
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
            periods.createInvoicingPeriod(dsp, first, last, "Coverage");
            var tda = projects.listAll().stream().filter(p -> p.getName().equals("TDA2")).findFirst().orElseThrow();
            var other = projects.listAll().stream().filter(p -> p.getClient().getName().equals("ECP")).findFirst().orElseThrow();
            var dan = projects.owners().stream().filter(o -> o.getName().equals("Dan")).findFirst().orElseThrow();
            var seb = projects.owners().stream().filter(o -> o.getName().equals("Seb")).findFirst().orElseThrow();
            var day = days.openDay(dan, first);
            day.record(tda, BigDecimal.ONE, java.time.LocalTime.of(9, 0), "first");
            var activity = day.getActivities().getFirst();
            for (var number : new String[]{"ONE", "TWO"})
                activity.addTicket(projects.createTicket(dsp, number));
            day.replicate(other, 3600, java.time.LocalTime.of(9, 30), "other",
                    java.util.UUID.randomUUID(), Activity.Origin.ANDROID);
            days.openDay(seb, first).record(tda, BigDecimal.ONE, null, "second");
            days.openDay(seb, first).record(tda, BigDecimal.ONE, null, "third");
            days.openDay(seb, last).record(tda, BigDecimal.ONE, null, "last");
            days.openDay(seb, first.minusDays(1)).record(tda, BigDecimal.ONE, null, "before");
            days.openDay(dan, last.plusDays(1)).record(tda, BigDecimal.ONE, java.time.LocalTime.of(11, 0), "after");
        });
        record Saved(String activityId, org.apache.causeway.applib.services.bookmark.Bookmark summary) {}
        var original = interactions.callAnonymous(() -> {
            var period = period("Coverage");
            var work = period.getActivities();
            var rows = period.getWorkingDays();
            assertThat(rows.getFirst().getReportingStatus()).isEqualTo("Overlapping bookings: 1, ticket issues: 1");
            assertThat(rows.getFirst().preview().bookedSeconds()).isEqualTo(3600);
            assertThatThrownBy(period::finalReports).isInstanceOf(IllegalStateException.class);
            assertThat(rows).extracting(PeriodWorkingDay::getActivityCount).containsExactly(1L, 2L, 1L);
            assertThat(rows).extracting(r -> r.getDay().getDate()).containsExactly(first, first, last);
            assertThat(rows).extracting(r -> r.toCalendarEvent().getTitle())
                    .containsExactly("Dan · 1 activity", "Seb · 2 activities", "Seb · 1 activity");
            var bookmark = bookmarks.bookmarkForElseFail(rows.get(1));
            assertThat(bookmarks.lookup(bookmark, PeriodWorkingDay.class).orElseThrow().getActivityCount()).isEqualTo(2);
            assertThat(work).extracting(Activity::getNotes).containsExactlyInAnyOrder("first", "second", "third", "last");
            period.amend("Coverage", last, last);
            return new Saved(work.getFirst().getUuid(), bookmark);
        });
        interactions.runAnonymous(() -> {
            var stale = bookmarks.lookup(original.summary(), PeriodWorkingDay.class).orElseThrow();
            assertThat(stale.getActivityCount()).isZero();
            assertThat(stale.preview().bookedSeconds()).isZero();
            assertThat(period("Coverage").getWorkingDays()).singleElement().satisfies(row -> assertThat(row.getDay().getDate()).isEqualTo(last));
            assertThat(period("Coverage").getActivities()).extracting(Activity::getNotes).containsExactly("last");
            assertThat(days.listDays().stream().flatMap(d -> d.getActivities().stream())
                    .filter(a -> a.getUuid().equals(original.activityId())).findFirst().orElseThrow().numbers()).hasSize(2);
        });
    }

    @Test void serializesConcurrentFirstPeriodsAndAmendments() throws Exception {
        var first = LocalDate.of(2028, 7, 1);
        compete(() -> periods.createInvoicingPeriod(client("HAL"), first, first.plusDays(3), "A"),
                () -> periods.createInvoicingPeriod(client("HAL"), first.plusDays(2), first.plusDays(4), "B"));
        interactions.runAnonymous(() -> {
            var client = client("Home");
            periods.createInvoicingPeriod(client, first, first, "Left");
            periods.createInvoicingPeriod(client, first.plusDays(2), first.plusDays(2), "Right");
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

    @Test void previewAndConfirmBothDecemberPartsIndependently() {
        var first = interactions.callAnonymous(() -> period("December 2026 Part 1").scope());
        var second = interactions.callAnonymous(() -> period("December 2026 Part 2").scope());
        var sheet = new StringBuilder("Date\tWork Item ID\tWI Description\tHours\tDays\tDescription\n");
        int[] dates = {1, 2, 3, 4, 7, 8, 9, 10, 11};
        for (int i = 0; i < 31; i++) {
            sheet.append(dates[i % dates.length]).append("/12/2026\tTEST-").append(i % 10)
                    .append("\tTitle\t").append(i == 0 ? 4 : 2).append("\t0.25\tWork\n");
        }
        sheet.append("14/12/2026\tTEST-1\tTitle\t1\t0.13\tPlanning\n")
                .append("14/12/2026\tTEST-2\tTitle\t1\t0.13\tPlanning\n")
                .append("14/12/2026\tTEST-2\tTitle\t2\t0.25\tDevelopment");
        var source = sheet.toString();
        var partOne = importer.preview(operator, first, source);
        assertThat(partOne.unresolved()).isEmpty();
        assertThat(partOne.preview().ignored()).extracting(SebSheet.Ignored::line).containsExactly(33, 34, 35);
        assertThatIllegalArgumentException().isThrownBy(() -> importer.confirm(operator, second, partOne, source));
        assertThat(importer.confirm(operator, first, partOne, source))
                .isEqualTo(new SebImport.Result(31, 0, 10, new BigDecimal("64.00")));
        var partTwo = importer.preview(operator, second, source);
        assertThat(partTwo.preview().ignored()).hasSize(31);
        assertThat(partTwo.unresolved()).containsExactly(LocalDate.of(2026, 12, 14));
        interactions.runAnonymous(() -> {
            var demo = period("December 2026 Part 2").getActivities();
            assertThat(demo).extracting(a -> a.getDay().getOwner().getName()).containsExactly("Dan", "Seb");
            demo.getLast().remove();
        });
        var clean = importer.preview(operator, second, source);
        assertThat(importer.confirm(operator, second, clean, source))
                .isEqualTo(new SebImport.Result(3, 0, 0, new BigDecimal("4.00")));
        interactions.runAnonymous(() -> {
            var activities = client("DSP").getInvoicingPeriods().stream()
                    .filter(p -> p.getStartDate().getYear() == 2026).flatMap(p -> p.getActivities().stream())
                    .filter(a -> a.getDay().getOwner().getName().equals("Seb")).toList();
            assertThat(activities).hasSize(34);
            assertThat(activities.stream().map(Activity::getHours).reduce(BigDecimal.ZERO, BigDecimal::add))
                    .isEqualByComparingTo("68");
        });
    }

    @Test void ignoresExcludedTicketDetailsAndRejectsStaleBoundaries() {
        var date = LocalDate.of(2028, 8, 1);
        interactions.runAnonymous(() -> periods.createInvoicingPeriod(client("DSP"), date, date.plusDays(5), "August"));
        var scope = interactions.callAnonymous(() -> period("August").scope());
        var source = "01/08/2028\tFIRST\tNew\t2\n07/08/2028\tFIRST\tChanged\t3\n07/08/2028\tOUTSIDE\tOther\t1";
        var review = importer.preview(operator, scope, source);
        assertThat(review.blockedReason()).isNull();
        assertThat(review.preview().tickets()).containsOnlyKeys("FIRST");
        assertThat(review.preview().days()).containsOnlyKeys(date);
        interactions.runAnonymous(() -> period("August").amend("Extended", date, date.plusDays(6)));
        assertThatIllegalArgumentException().isThrownBy(() -> importer.confirm(operator, scope, review, source));
        assertThatIllegalArgumentException().isThrownBy(() -> importer.preview(operator, scope, source))
                .withMessageContaining("Reopen Import Seb");
        interactions.runAnonymous(() -> {
            assertThat(period("Extended").getActivities()).isEmpty();
            assertThat(projects.tickets()).extracting(Ticket::getNumber).doesNotContain("FIRST", "OUTSIDE");
        });
    }
}
