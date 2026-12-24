package com.danhaywood.timesheetapp;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.*;

class WorkingDayTest {
    @Test void descriptionIsIndependentOfAliases() {
        var uuid = two.getUuid();
        two.edit("TDA2", "#112233", "Old, Historic");
        two.describe("Case, punctuation!\nNew line");
        assertThat(two.default0Describe()).isEqualTo("Case, punctuation!\nNew line");
        two.describe(" ");
        assertThat(two.getDescription()).isNull();
        assertThat(two.getAliases()).isEqualTo("Old, Historic");
        assertThat(two.getPalettePosition()).isEqualTo(1);
        assertThat(two.getClient()).isSameAs(dsp);
        assertThat(two.getUuid()).isEqualTo(uuid);
    }

    @Test void changeAndClearTheDefaultWithoutRenumbering() {
        dsp.changeTicketPrefix(" ab- ");
        var existing = new Ticket(dsp, dsp.enteredNumber("002"));
        dsp.rename("Renamed");
        assertThat(dsp.enteredNumber("ab-002")).isEqualTo("AB-002");
        dsp.changeTicketPrefix(" ");
        assertThat(dsp.enteredNumber("003")).isEqualTo("003");
        assertThat(existing.getNumber()).isEqualTo("AB-002");
    }

    private final Client dsp = new Client("DSP", true, Client.TicketPolicy.ITEMISED);
    private final Client ecp = new Client("ECP", true, Client.TicketPolicy.OPTIONAL);
    private final Project one = new Project(dsp, "TDA1", "#123456", null, 0);
    private final Project two = new Project(dsp, "TDA2", "#123456", null, 1);
    private final Project other = new Project(ecp, "BA-CM", "#123456", null, 2);
    private final LocalDate date = LocalDate.of(2026, 12, 21);
    private final WorkingDay day = new WorkingDay(new TimesheetOwner("Dan", hours("0.25"), true), date);

    private static BigDecimal hours(String number) { return new BigDecimal(number); }

    @Test void allowDraftAndPreserveBreakdownOnCorrection() {
        day.record(one, hours(".50"), LocalTime.NOON, null);
        var a = day.getActivities().getFirst();
        assertThat(a.getExportStatus()).isEqualTo("Missing work item");
        for (int i = 1; i <= 3; i++) a.addTicket(new Ticket(dsp, "WI#" + i));
        assertThat(a.getExportStatus()).isEqualTo("Multiple work items");
        assertThat(day.getTotalHours()).isEqualByComparingTo(".50");
        assertThat(day.projectHours(one)).isEqualByComparingTo(".50");
        assertThat(day.clientHours(dsp)).isEqualByComparingTo(".50");
        dsp.configure(false, Client.TicketPolicy.ITEMISED);
        assertThat(day.clientHours(dsp)).isZero();
        assertThat(day.projectHours(one)).isEqualByComparingTo(".50");
        a.removeTicket("WI#3").removeTicket("WI#2");
        assertThat(a.getExportStatus()).isEqualTo("Ready");
        a.correct(hours("1"), LocalTime.NOON, "updated");
        assertThat(a.getTicketNumbers()).isEqualTo("WI#1");
        assertThat(a.getExportStatus()).isEqualTo("Ready");
    }

    @Test void decimalBookingsNeedNoPlacement() {
        var seb = new WorkingDay(new TimesheetOwner("Seb", hours(".50"), false), date);
        var decimal = new WorkingDay(new TimesheetOwner("Decimal", hours(".01"), false), date);
        seb.record(one, hours("2.50"), null, null);
        decimal.record(other, hours("1.35"), null, null);
        var work = seb.getActivities().getFirst();
        assertThat(work.getEndTime()).isNull();
        assertThat(work.getExportStatus()).isEqualTo("Missing work item");
        assertThatIllegalArgumentException().isThrownBy(() -> seb.record(one, hours("1.25"), null, null));
        assertThatIllegalArgumentException().isThrownBy(() -> work.correct(hours("1.25"), null, null));
        var ticket = new Ticket(dsp, "WI#001");
        work.addTicket(ticket);
        assertThat(work.getExportStatus()).isEqualTo("Ready");
        assertThat(decimal.getActivities().getFirst().getExportStatus()).isEqualTo("Ready");
        assertThat(decimal.getTotalHours()).isEqualByComparingTo("1.35");
        assertThatIllegalArgumentException().isThrownBy(() -> seb.record(one, hours(".011"), null, null));
    }

    @Test void validateBothSidesBeforeMovingABoundary() {
        day.record(one, hours("1"), LocalTime.of(22, 0), null);
        day.record(two, hours("1"), LocalTime.of(23, 0), null);
        var a = day.getActivities().getFirst();
        var b = day.getActivities().getLast();
        assertThat(b.getEndTime()).isEqualTo("24:00");
        assertThatIllegalArgumentException().isThrownBy(() -> a.adjustBoundary(LocalTime.of(22, 0)));
        assertThatIllegalArgumentException().isThrownBy(() -> a.adjustBoundary(LocalTime.of(22, 5)));
        assertThatIllegalArgumentException().isThrownBy(() -> b.correct(hours("1.25"), b.getStartTime(), null));
        assertThatIllegalArgumentException().isThrownBy(() -> a.correct(hours("1.25"), a.getStartTime(), null));
        assertThat(a.getEndTime()).isEqualTo("23:00");
        a.adjustBoundary(LocalTime.of(22, 45));
        assertThat(a.getHours()).isEqualByComparingTo(".75");
        assertThat(b.getHours()).isEqualByComparingTo("1.25");
        assertThat(day.getTotalHours()).isEqualByComparingTo("2");
        assertThatIllegalArgumentException().isThrownBy(() -> day.record(one, hours(".30"), null, null));
        assertThatIllegalArgumentException().isThrownBy(() -> day.record(one, hours("0"), null, null));
    }

    @Test void transferOnlyWithinDayAndClient() {
        for (Project project : new Project[]{one, two, other}) day.record(project, hours("1"), LocalTime.NOON.plusHours(day.getActivities().size()), null);
        var a = day.getActivities().get(0);
        var b = day.getActivities().get(1);
        var c = day.getActivities().get(2);
        var ticket = new Ticket(dsp, "WI#001");
        a.addTicket(ticket);
        assertThatIllegalArgumentException().isThrownBy(() -> a.addTicket(ticket));
        assertThatIllegalArgumentException().isThrownBy(() -> a.moveTicket("WI#001", c));
        var tomorrow = new WorkingDay(day.getOwner(), date.plusDays(1));
        tomorrow.record(one, hours("1"), LocalTime.NOON, null);
        assertThatIllegalArgumentException().isThrownBy(() -> a.moveTicket("WI#001", tomorrow.getActivities().getFirst()));
        assertThat(a.choices1MoveTicket("WI#001")).containsExactly(b);
        a.moveTicket("WI#001", b);
        assertThat(a.numbers()).isEmpty();
        assertThat(b.getExportStatus()).isEqualTo("Ready");
        assertThat(day.getTotalHours()).isEqualByComparingTo("3");
        two.toggleActive();
        assertThat(day.getActivities()).contains(b);
        assertThat(day.getTotalHours()).isEqualByComparingTo("3");
        assertThatIllegalArgumentException().isThrownBy(() -> day.record(two, hours("1"), null, null));
        b.remove();
        assertThat(day.getTotalHours()).isEqualByComparingTo("2");
    }

    @Test void preservesExactIntervalsAndRejectsInvalidChangesAtomically() {
        var minutes = new WorkingDay(TimesheetOwner.wholeMinutes("Andi", true), date);
        minutes.add(other, 28 * 60, LocalTime.of(9, 1), null);
        minutes.add(other, 24 * 60, LocalTime.of(9, 29), null);
        var left = minutes.getActivities().getFirst();
        var right = minutes.getActivities().getLast();
        left.adjustBoundary(LocalTime.of(9, 30));
        assertThatIllegalArgumentException().isThrownBy(() -> left.adjustBoundary(LocalTime.of(9, 31, 1)));
        assertThatIllegalArgumentException().isThrownBy(() -> minutes.correct(left, 30 * 60, left.getStartTime(), null));
        assertThatIllegalArgumentException().isThrownBy(() -> minutes.add(other, 61, null, null));
        assertThat(left.durationSeconds()).isEqualTo(29 * 60);
        assertThat(right.durationSeconds()).isEqualTo(23 * 60);
        assertThat(right.getStartTime()).isEqualTo(LocalTime.of(9, 30));
        assertThat(right.getEndTime()).isEqualTo("09:53");
        day.record(one, hours(".75"), LocalTime.of(9, 0), null);
        var dan = day.getActivities().getFirst();
        assertThatIllegalArgumentException().isThrownBy(() -> dan.correct(hours(".75"), LocalTime.of(9, 5), null));
        assertThat(dan.getEndTime()).isEqualTo("09:45");
    }

    @Test void minuteActionsRejectMixedInputsAndPreserveExactTicketTransfers() {
        var minutes = new WorkingDay(TimesheetOwner.wholeMinutes("Custom", true), date);
        var start = LocalTime.of(23, 59);
        assertThat(minutes.validateRecordMinutes(other, start, LocalTime.MIDNIGHT, 1, null)).isNotNull();
        assertThat(minutes.validateRecordMinutes(other, start, null, null, null)).isNotNull();
        minutes.recordMinutes(other, start, LocalTime.MIDNIGHT, null, null);
        assertThatIllegalArgumentException().isThrownBy(() -> minutes.recordMinutes(other, null, null, 215, null));
        minutes.recordMinutes(other, LocalTime.of(5, 55), LocalTime.of(9, 30), null, null);
        var a = minutes.getActivities().getLast();
        var b = minutes.getActivities().getFirst();
        assertThat(a.getEndTime()).isEqualTo("24:00");
        assertThat(a.default1CorrectMinutes()).isEqualTo(LocalTime.MIDNIGHT);
        assertThat(b.default2CorrectMinutes()).isNull();
        assertThatIllegalArgumentException().isThrownBy(() -> a.correctMinutes(start, null, null, null));
        var workItem = new Ticket(ecp, "1");
        assertThat(a.validateAddTicket(null)).isNotNull();
        assertThat(a.validateAddTicket(new Ticket(dsp, "1"))).isNotNull();
        a.addTicket(workItem);
        assertThat(a.validateAddTicket(workItem)).isNotNull();
        a.moveTicket("1", b);
        assertThat(b.getTicketNumbers()).isEqualTo("1");
        assertThat(a.numbers()).isEmpty();
    }

    @Test void ownerPlacementCannotBeEditedAsAnOrdinaryProperty() {
        assertThat(java.util.Arrays.stream(TimesheetOwner.class.getMethods()).map(java.lang.reflect.Method::getName))
                .doesNotContain("setRecordsTimes");
    }

    @Test void recordingPolicyIsIndependentOfPrecision() {
        var seb = new WorkingDay(new TimesheetOwner("Seb", hours(".50"), false), date);
        assertThatIllegalArgumentException().isThrownBy(() -> seb.addEntry(one, 1800, LocalTime.NOON, null));
        assertThatIllegalArgumentException().isThrownBy(() -> day.addEntry(one, 1800, null, null));
        assertThatIllegalArgumentException().isThrownBy(() -> day.replicate(one, 900, null, null,
                java.util.UUID.randomUUID(), Activity.Origin.ANDROID));
        assertThat(seb.getActivities()).isEmpty();
        seb.record(one, hours("1"), null, null);
        assertThatIllegalArgumentException().isThrownBy(() -> seb.getActivities().getFirst().correct(hours("1"), LocalTime.NOON, null));
        var totals = DayReport.preview(seb, a -> true);
        assertThat(totals.bookedSeconds()).isEqualTo(3600);
        assertThat(totals.distinctSeconds()).isZero();
        assertThat(totals.overlapping()).isEmpty();
    }

    private Activity phone(Project project, int hour, int minute, long seconds) {
        return day.replicate(project, seconds, LocalTime.of(hour, minute), "Phone",
                java.util.UUID.randomUUID(), Activity.Origin.ANDROID);
    }

    @Test void reportUsesWholeDayAndRechecksBeforeFinalising() {
        var web = day.addEntry(other, 3600, LocalTime.of(9, 30), "Restricted");
        var safe = day.addEntry(other, 900, LocalTime.of(10, 30), null);
        var local = phone(one, 9, 0, 3600);
        var summary = DayReport.preview(day, a -> a != safe);
        assertThat(summary.bookedSeconds()).isEqualTo(7200);
        assertThat(summary.distinctSeconds()).isEqualTo(5400);
        assertThat(summary.excessSeconds()).isEqualTo(1800);
        assertThat(summary.overlapping()).containsExactlyInAnyOrder(web.getUuid(), local.getUuid());
        assertThat(DayReport.finalise(day, a -> a == safe).bookedSeconds()).isEqualTo(900);
        ecp.configure(false, Client.TicketPolicy.OPTIONAL);
        var filtered = DayReport.preview(day, a -> a == local);
        assertThat(filtered.overlapping()).containsExactly(local.getUuid());
        assertThat(filtered.toString()).doesNotContain(web.getUuid(), "Restricted");
        assertThatIllegalStateException().isThrownBy(() -> DayReport.finalise(day, a -> a == web));
        local.correct(hours("1"), LocalTime.of(9, 0), "Notes only");
        local.correct(hours(".75"), LocalTime.of(9, 0), "Shorter");
        assertThatIllegalArgumentException().isThrownBy(() -> local.correct(hours("1"), LocalTime.of(9, 0), null));
        assertThatIllegalArgumentException().isThrownBy(() -> local.correct(hours(".25"), LocalTime.of(10, 30), null));
        local.correct(hours(".50"), LocalTime.of(9, 0), "Corrected");
        assertThat(local.getOrigin()).isEqualTo(Activity.Origin.ANDROID);
        assertThat(DayReport.preview(day, a -> true).overlapping()).isEmpty();
        assertThatIllegalStateException().isThrownBy(() -> DayReport.finalise(day, a -> true));
        local.addTicket(new Ticket(dsp, "WI#001"));
        assertThat(DayReport.finalise(day, a -> true).missingAllocation()).isEmpty();
    }

    @Test void tripleAndNestedClashesDoNotDoubleCountExcess() {
        var first = phone(one, 9, 0, 3600);
        phone(two, 9, 0, 3600);
        phone(other, 9, 0, 3600);
        var report = DayReport.preview(day, a -> true);
        assertThat(report.overlapping()).hasSize(3);
        assertThat(report.excessSeconds()).isEqualTo(7200);
        first.remove();
        phone(one, 9, 15, 900);
        assertThat(DayReport.preview(day, a -> true).excessSeconds()).isEqualTo(4500);
    }

    @Test void boundaryCannotTransferAnExistingClash() {
        var left = phone(one, 9, 0, 3600);
        var right = phone(two, 10, 0, 3600);
        phone(other, 10, 15, 900);
        assertThatIllegalArgumentException().isThrownBy(() -> left.adjustBoundary(LocalTime.of(10, 30)));
        assertThat(left.getEndTime()).isEqualTo("10:00");
        assertThat(right.getStartTime()).isEqualTo(LocalTime.of(10, 0));
    }

    @Test void roundsOnlyAfterSummingEachGroup() {
        var minutes = new WorkingDay(TimesheetOwner.wholeMinutes("Andi", true), LocalDate.of(2026, 4, 28));
        minutes.add(other, 88 * 60, LocalTime.of(3, 42), null);
        minutes.add(other, 81 * 60, LocalTime.of(5, 27), null);
        minutes.add(other, 52 * 60, LocalTime.of(9, 5), null);
        minutes.add(other, 28 * 60, LocalTime.of(9, 59), null);
        assertThat(minutes.getActivities().getLast().getHours()).isEqualByComparingTo(".47");
        assertThat(minutes.getTotalHours()).isEqualByComparingTo("4.15");
        assertThat(minutes.projectHours(other)).isEqualByComparingTo("4.15");
        assertThat(minutes.clientHours(ecp)).isEqualByComparingTo("4.15");
    }
}
