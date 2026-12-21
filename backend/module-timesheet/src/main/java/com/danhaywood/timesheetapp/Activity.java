package com.danhaywood.timesheetapp;

import java.math.BigDecimal;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

import jakarta.inject.Named;
import jakarta.persistence.*;
import org.apache.causeway.applib.annotation.*;
import org.apache.causeway.applib.annotation.Parameter;

@Entity
@DomainObjectLayout(cssClassFa = "fa-clock")
@Named("timesheet.Activity")
@DomainObject
public class Activity extends RecordBase {
    @ManyToOne(optional = false)
    private WorkingDay day;
    @ManyToOne(optional = false)
    private Project project;
    private long durationSeconds;
    private LocalTime startTime;
    @Column(length = 2000)
    private String notes;
    private boolean archived;
    @OneToMany(mappedBy = "activity", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ActivityTicket> tickets = new ArrayList<>();

    protected Activity() {}

    Activity(WorkingDay day, Project project, long durationSeconds, LocalTime start, String notes) {
        this.day = day;
        this.project = project;
        replace(durationSeconds, start, notes);
    }

    void replace(long durationSeconds, LocalTime start, String notes) {
        this.durationSeconds = durationSeconds;
        this.startTime = start;
        this.notes = notes;
    }

    public String title() {
        return project.getName() + " / " + (startTime == null ? getHours() + " h" : startTime + "–" + getEndTime());
    }
    public WorkingDay getDay() { return day; }
    public Project getProject() { return project; }
    long durationSeconds() { return durationSeconds; }
    public BigDecimal getHours() { return BookingTime.hours(durationSeconds); }
    public LocalTime getStartTime() { return startTime; }
    @PropertyLayout(multiLine = 4)
    public String getNotes() { return notes; }
    public boolean isArchived() { return archived; }
    public List<ActivityTicket> getTickets() { return List.copyOf(tickets); }

    long endSecond() { return startTime.toSecondOfDay() + durationSeconds; }
    public String getEndTime() {
        if (startTime == null) return null;
        return endSecond() == 86400 ? "24:00" : LocalTime.ofSecondOfDay(endSecond()).toString();
    }

    @Action public Activity correct(BigDecimal hours,
            @Parameter(optionality = Optionality.OPTIONAL) LocalTime startTime,
            @Parameter(optionality = Optionality.OPTIONAL, maxLength = 2000) @ParameterLayout(multiLine = 4) String notes) {
        day.correct(this, day.getOwner().decimalSeconds(hours), startTime, notes);
        return this;
    }
    public BigDecimal default0Correct() { return getHours(); }
    public LocalTime default1Correct() { return startTime; }
    public String default2Correct() { return notes; }
    public String validateCorrect(BigDecimal hours, LocalTime startTime, String notes) {
        return day.problem(hours, startTime, this);
    }

    public boolean hideCorrect() { return day.getOwner().isWholeMinutes(); }

    @Action public Activity correctMinutes(
            @Parameter(optionality = Optionality.OPTIONAL) LocalTime startTime,
            @Parameter(optionality = Optionality.OPTIONAL) LocalTime endTime,
            @Parameter(optionality = Optionality.OPTIONAL) Integer unscheduledMinutes,
            @Parameter(optionality = Optionality.OPTIONAL, maxLength = 2000) @ParameterLayout(multiLine = 4) String notes) {
        day.correct(this, day.getOwner().minuteBooking(startTime, endTime, unscheduledMinutes), startTime, notes);
        return this;
    }
    public boolean hideCorrectMinutes() { return !day.getOwner().isWholeMinutes(); }
    public LocalTime default0CorrectMinutes() { return startTime; }
    public LocalTime default1CorrectMinutes() {
        return startTime == null ? null : startTime.plusSeconds(durationSeconds);
    }
    public Integer default2CorrectMinutes() {
        return startTime == null ? Math.toIntExact(durationSeconds / 60) : null;
    }
    public String default3CorrectMinutes() { return notes; }
    public String validateCorrectMinutes(LocalTime startTime, LocalTime endTime, Integer unscheduledMinutes, String notes) {
        return day.minuteProblem(startTime, endTime, unscheduledMinutes, this);
    }

    @Action public WorkingDay adjustBoundary(LocalTime boundary) {
        day.adjustBoundary(this, boundary);
        return day;
    }

    @Action public Activity toggleArchived() {
        day.changed(this);
        archived = !archived;
        return this;
    }

    @Action(semantics = SemanticsOf.NON_IDEMPOTENT_ARE_YOU_SURE)
    public WorkingDay remove() {
        day.remove(this);
        return day;
    }

    void checkTicket(Ticket ticket) {
        if (!project.getClient().getUuid().equals(ticket.getClient().getUuid()))
            throw new IllegalArgumentException("Choose a ticket for " + project.getClient().getName());
        if (tickets.stream().anyMatch(t -> t.getTicket().getUuid().equals(ticket.getUuid())))
            throw new IllegalArgumentException("Ticket already linked");
    }

    @Action public Activity addTicket(Ticket ticket,
            @Parameter(optionality = Optionality.OPTIONAL) BigDecimal allocatedHours) {
        checkTicket(ticket);
        var amount = allocatedHours == null ? null : day.getOwner().decimalSeconds(allocatedHours);
        day.changed(this);
        attach(ticket, amount);
        return this;
    }

    public boolean hideAddTicket() { return day.getOwner().isWholeMinutes(); }

    @Action public Activity addTicketMinutes(Ticket ticket,
            @Parameter(optionality = Optionality.OPTIONAL) Integer allocatedMinutes) {
        checkTicket(ticket);
        var amount = allocatedMinutes == null ? null : day.getOwner().minuteSeconds(allocatedMinutes);
        day.changed(this);
        attach(ticket, amount);
        return this;
    }
    public boolean hideAddTicketMinutes() { return !day.getOwner().isWholeMinutes(); }
    public Integer default1AddTicketMinutes() {
        return tickets.isEmpty() ? Math.toIntExact(durationSeconds / 60) : null;
    }

    public String validateAddTicketMinutes(Ticket ticket, Integer allocatedMinutes) {
        if (ticket == null) return "Choose a ticket";
        try {
            checkTicket(ticket);
            if (allocatedMinutes != null) day.getOwner().minuteSeconds(allocatedMinutes);
            return null;
        } catch (IllegalArgumentException ex) {
            return ex.getMessage();
        }
    }

    public String validateAddTicket(Ticket ticket, BigDecimal allocatedHours) {
        if (ticket == null) return "Choose a ticket";
        try {
            checkTicket(ticket);
            if (allocatedHours != null) day.getOwner().decimalSeconds(allocatedHours);
            return null;
        } catch (IllegalArgumentException ex) {
            return ex.getMessage();
        }
    }

    void attach(Ticket ticket, Long amount) { tickets.add(new ActivityTicket(this, ticket, amount)); }
    void detach(ActivityTicket link) { tickets.remove(link); }

    private long allocatedSeconds() {
        return tickets.stream().map(ActivityTicket::allocatedSeconds).filter(java.util.Objects::nonNull)
                .reduce(0L, Math::addExact);
    }

    public BigDecimal getAllocatedHours() { return BookingTime.hours(allocatedSeconds()); }

    public String getExportStatus() {
        if (project.getClient().getTicketPolicy() == Client.TicketPolicy.OPTIONAL) return "Ready";
        if (tickets.isEmpty()) return "Missing work item";
        long minimum = day.getOwner().incrementSeconds() * tickets.size();
        if (minimum > durationSeconds) return "Needs at least " + BookingTime.hours(minimum) + " h";
        if (tickets.stream().anyMatch(t -> t.allocatedSeconds() == null)) return "Missing allocation";
        int comparison = Long.compare(allocatedSeconds(), durationSeconds);
        if (comparison < 0) return "Underallocated";
        if (comparison > 0) return "Overallocated";
        return "Ready";
    }
}
