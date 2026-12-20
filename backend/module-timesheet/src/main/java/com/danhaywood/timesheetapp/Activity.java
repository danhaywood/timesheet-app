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
@Named("timesheet.Activity")
@DomainObject
public class Activity extends RecordBase {
    @ManyToOne(optional = false)
    private WorkingDay day;
    @ManyToOne(optional = false)
    private Project project;
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal hours;
    private LocalTime startTime;
    @Column(length = 2000)
    private String notes;
    private boolean archived;
    @OneToMany(mappedBy = "activity", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ActivityTicket> tickets = new ArrayList<>();

    protected Activity() {}

    Activity(WorkingDay day, Project project, BigDecimal hours, LocalTime start, String notes) {
        this.day = day;
        this.project = project;
        replace(hours, start, notes);
    }

    void replace(BigDecimal hours, LocalTime start, String notes) {
        this.hours = hours;
        this.startTime = start;
        this.notes = notes;
    }

    public String title() {
        return project.getName() + " / " + (startTime == null ? hours + " h" : startTime + "–" + getEndTime());
    }
    public WorkingDay getDay() { return day; }
    public Project getProject() { return project; }
    public BigDecimal getHours() { return hours; }
    public LocalTime getStartTime() { return startTime; }
    public String getNotes() { return notes; }
    public boolean isArchived() { return archived; }
    public List<ActivityTicket> getTickets() { return List.copyOf(tickets); }

    int endSecond() { return startTime.toSecondOfDay() + WorkingDay.seconds(hours); }
    public String getEndTime() {
        if (startTime == null) return null;
        return endSecond() == 86400 ? "24:00" : LocalTime.ofSecondOfDay(endSecond()).toString();
    }

    @Action public Activity correct(BigDecimal hours,
            @Parameter(optionality = Optionality.OPTIONAL) LocalTime startTime,
            @Parameter(optionality = Optionality.OPTIONAL, maxLength = 2000) String notes) {
        day.correct(this, hours, startTime, notes);
        return this;
    }
    public BigDecimal default0Correct() { return hours; }
    public LocalTime default1Correct() { return startTime; }
    public String default2Correct() { return notes; }
    public String validateCorrect(BigDecimal hours, LocalTime startTime, String notes) {
        return day.problem(hours, startTime, this);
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
        var amount = allocatedHours == null ? null : day.getOwner().check(allocatedHours);
        day.changed(this);
        attach(ticket, amount);
        return this;
    }

    public String validateAddTicket(Ticket ticket, BigDecimal allocatedHours) {
        if (ticket == null) return "Choose a ticket";
        try {
            checkTicket(ticket);
            if (allocatedHours != null) day.getOwner().check(allocatedHours);
            return null;
        } catch (IllegalArgumentException ex) {
            return ex.getMessage();
        }
    }

    void attach(Ticket ticket, BigDecimal amount) { tickets.add(new ActivityTicket(this, ticket, amount)); }
    void detach(ActivityTicket link) { tickets.remove(link); }

    public BigDecimal getAllocatedHours() {
        return tickets.stream().map(ActivityTicket::getAllocatedHours).filter(java.util.Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public String getExportStatus() {
        if (project.getClient().getTicketPolicy() == Client.TicketPolicy.OPTIONAL) return "Ready";
        if (tickets.isEmpty()) return "Missing work item";
        var minimum = day.getOwner().getBookingIncrement().multiply(BigDecimal.valueOf(tickets.size()));
        if (minimum.compareTo(hours) > 0) return "Needs at least " + minimum + " h";
        if (tickets.stream().anyMatch(t -> t.getAllocatedHours() == null)) return "Missing allocation";
        int comparison = getAllocatedHours().compareTo(hours);
        if (comparison < 0) return "Underallocated";
        if (comparison > 0) return "Overallocated";
        return "Ready";
    }
}
