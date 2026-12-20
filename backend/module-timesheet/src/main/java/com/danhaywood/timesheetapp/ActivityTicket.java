package com.danhaywood.timesheetapp;

import java.math.BigDecimal;
import java.util.List;

import jakarta.inject.Named;
import jakarta.persistence.*;
import org.apache.causeway.applib.annotation.*;
import org.apache.causeway.applib.annotation.Parameter;

@Entity
@Table(uniqueConstraints = @UniqueConstraint(columnNames = {"activity_id", "ticket_id"}))
@Named("timesheet.ActivityTicket")
@DomainObject
public class ActivityTicket extends RecordBase {
    @ManyToOne(optional = false) @JoinColumn(name = "activity_id")
    private Activity activity;
    @ManyToOne(optional = false) @JoinColumn(name = "ticket_id")
    private Ticket ticket;
    @Column(precision = 12, scale = 2)
    private BigDecimal allocatedHours;

    protected ActivityTicket() {}

    ActivityTicket(Activity activity, Ticket ticket, BigDecimal hours) {
        this.activity = activity;
        this.ticket = ticket;
        allocatedHours = hours;
    }

    public String title() { return ticket.title(); }
    public Activity getActivity() { return activity; }
    public Ticket getTicket() { return ticket; }
    public BigDecimal getAllocatedHours() { return allocatedHours; }

    @Action public Activity allocate(@Parameter(optionality = Optionality.OPTIONAL) BigDecimal hours) {
        var day = activity.getDay();
        var amount = hours == null ? null : day.getOwner().check(hours);
        day.changed(activity);
        allocatedHours = amount;
        return activity;
    }
    public BigDecimal default0Allocate() { return allocatedHours; }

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
