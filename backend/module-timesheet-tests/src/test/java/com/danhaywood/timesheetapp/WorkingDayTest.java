package com.danhaywood.timesheetapp;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.*;

class WorkingDayTest {
    private final Client dsp = new Client("DSP", true, Client.TicketPolicy.ITEMISED);
    private final Client ecp = new Client("ECP", true, Client.TicketPolicy.OPTIONAL);
    private final Project one = new Project(dsp, "TDA1", "#123456", null, 0);
    private final Project two = new Project(dsp, "TDA2", "#123456", null, 1);
    private final Project other = new Project(ecp, "BA-CM", "#123456", null, 2);
    private final LocalDate date = LocalDate.of(2026, 12, 21);
    private final WorkingDay day = new WorkingDay(new TimesheetOwner("Dan", hours("0.25")), date);

    private static BigDecimal hours(String number) { return new BigDecimal(number); }

    @Test void allowDraftAndPreserveBreakdownOnCorrection() {
        day.record(one, hours(".50"), LocalTime.NOON, null);
        var a = day.getActivities().getFirst();
        assertThat(a.getExportStatus()).isEqualTo("Missing work item");
        for (int i = 1; i <= 3; i++) a.addTicket(new Ticket(dsp, "WI#" + i), null);
        assertThat(a.getExportStatus()).isEqualTo("Needs at least 0.75 h");
        assertThat(day.getTotalHours()).isEqualByComparingTo(".50");
        assertThat(day.projectHours(one)).isEqualByComparingTo(".50");
        assertThat(day.clientHours(dsp)).isEqualByComparingTo(".50");
        dsp.configure(false, Client.TicketPolicy.ITEMISED);
        assertThat(day.clientHours(dsp)).isZero();
        assertThat(day.projectHours(one)).isEqualByComparingTo(".50");
        a.getTickets().getLast().unlink();
        assertThat(a.getExportStatus()).isEqualTo("Missing allocation");
        var first = a.getTickets().getFirst();
        assertThatIllegalArgumentException().isThrownBy(() -> first.allocate(hours(".10")));
        a.getTickets().forEach(link -> link.allocate(hours(".25")));
        assertThat(a.getExportStatus()).isEqualTo("Ready");
        a.correct(hours("1"), LocalTime.NOON, "updated");
        assertThat(a.getAllocatedHours()).isEqualByComparingTo(".50");
        assertThat(a.getExportStatus()).isEqualTo("Underallocated");
        first.allocate(hours("1.00"));
        assertThat(a.getExportStatus()).isEqualTo("Overallocated");
    }

    @Test void decimalBookingsNeedNoPlacement() {
        var seb = new WorkingDay(new TimesheetOwner("Seb", hours(".01")), date);
        var andi = new WorkingDay(new TimesheetOwner("Andi", hours(".01")), date);
        seb.record(one, hours("2.20"), null, null);
        andi.record(other, hours("1.35"), null, null);
        var work = seb.getActivities().getFirst();
        assertThat(work.getEndTime()).isNull();
        assertThat(work.getExportStatus()).isEqualTo("Missing work item");
        work.addTicket(new Ticket(dsp, "WI#001"), hours("2.20"));
        assertThat(work.getExportStatus()).isEqualTo("Ready");
        assertThat(andi.getActivities().getFirst().getExportStatus()).isEqualTo("Ready");
        assertThat(andi.getTotalHours()).isEqualByComparingTo("1.35");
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
        for (Project project : new Project[]{one, two, other}) day.record(project, hours("1"), null, null);
        var a = day.getActivities().get(0);
        var b = day.getActivities().get(1);
        var c = day.getActivities().get(2);
        var ticket = new Ticket(dsp, "WI#001");
        a.addTicket(ticket, hours("1"));
        var link = a.getTickets().getFirst();
        assertThatIllegalArgumentException().isThrownBy(() -> a.addTicket(ticket, null));
        assertThatIllegalArgumentException().isThrownBy(() -> link.moveTo(c));
        var tomorrow = new WorkingDay(day.getOwner(), date.plusDays(1));
        tomorrow.record(one, hours("1"), null, null);
        assertThatIllegalArgumentException().isThrownBy(() -> link.moveTo(tomorrow.getActivities().getFirst()));
        assertThat(link.choices0MoveTo()).containsExactly(b);
        link.moveTo(b);
        assertThat(a.getTickets()).isEmpty();
        assertThat(b.getExportStatus()).isEqualTo("Ready");
        assertThat(day.getTotalHours()).isEqualByComparingTo("3");
        b.toggleArchived();
        two.toggleActive();
        assertThat(b.isArchived()).isTrue();
        assertThatIllegalArgumentException().isThrownBy(() -> day.record(two, hours("1"), null, null));
        b.remove();
        assertThat(day.getTotalHours()).isEqualByComparingTo("2");
    }
}
