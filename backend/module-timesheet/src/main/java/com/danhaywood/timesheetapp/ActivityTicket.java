package com.danhaywood.timesheetapp;

import java.math.BigDecimal;
import java.util.List;

import jakarta.inject.Named;
import jakarta.persistence.*;
import org.apache.causeway.applib.annotation.*;
import org.apache.causeway.applib.annotation.Parameter;

@Entity
@DomainObjectLayout(cssClassFa = "fa-link")
@Table(uniqueConstraints = @UniqueConstraint(columnNames = {"activity_id", "ticket_id"}))
@Named("timesheet.ActivityTicket")
@DomainObject
public class ActivityTicket extends RecordBase {
    @ManyToOne(optional = false) @JoinColumn(name = "activity_id")
    private Activity activity;
    @ManyToOne(optional = false) @JoinColumn(name = "ticket_id")
    private Ticket ticket;
    private Long allocatedSeconds;

    protected ActivityTicket() {}

    ActivityTicket(Activity activity, Ticket ticket, Long seconds) {
        this.activity = activity;
        this.ticket = ticket;
        allocatedSeconds = seconds;
    }

    public String title() { return ticket.title(); }
    public Activity getActivity() { return activity; }
    public Ticket getTicket() { return ticket; }
    Long allocatedSeconds() { return allocatedSeconds; }
    public BigDecimal getAllocatedHours() {
        return allocatedSeconds == null ? null : BookingTime.hours(allocatedSeconds);
    }

    @Action public Activity allocate(@Parameter(optionality = Optionality.OPTIONAL) BigDecimal hours) {
        var day = activity.getDay();
        var amount = hours == null ? null : day.getOwner().decimalSeconds(hours);
        day.changed(activity);
        allocatedSeconds = amount;
        return activity;
    }
    public BigDecimal default0Allocate() { return getAllocatedHours(); }

    public boolean hideAllocate() { return activity.getDay().getOwner().isWholeMinutes(); }

    @Action public Activity allocateMinutes(@Parameter(optionality = Optionality.OPTIONAL) Integer minutes) {
        var day = activity.getDay();
        var amount = minutes == null ? null : day.getOwner().minuteSeconds(minutes);
        day.changed(activity);
        allocatedSeconds = amount;
        return activity;
    }
    public boolean hideAllocateMinutes() { return !activity.getDay().getOwner().isWholeMinutes(); }
    public Integer default0AllocateMinutes() {
        return allocatedSeconds == null ? null : Math.toIntExact(allocatedSeconds / 60);
    }

    void reassign(Activity destination) {
        activity.detach(this);
        activity = destination;
        destination.receive(this);
    }

    @Action public Activity unlink() {
        activity.getDay().changed(activity);
        activity.detach(this);
        return activity;
    }

    @Action public WorkingDay moveTo(Activity destination) {
        var day = activity.getDay();
        day.transfer(this, destination);
        return day;
    }
    public List<Activity> choices0MoveTo() {
        return activity.getDay().getActivities().stream()
                .filter(a -> a.getProject().getClient().getUuid().equals(ticket.getClient().getUuid()))
                .filter(a -> a.getTickets().stream().noneMatch(t -> t.getTicket().getUuid().equals(ticket.getUuid())))
                .toList();
    }
}
