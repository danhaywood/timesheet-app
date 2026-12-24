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
    public enum Origin { ANDROID, WEB, IMPORT }

    @Enumerated(EnumType.STRING)
    @Column(name = "creation_origin", nullable = false, updatable = false, length = 16)
    private Origin origin;
    public Origin getOrigin() { return origin; }

    private long durationSeconds;
    private LocalTime startTime;
    @Column(length = 2000)
    private String notes;
    @Lob @Column(nullable = false)
    private String ticketNumbers = "";

    @jakarta.inject.Inject @Transient Projects catalogue;

    protected Activity() {}

    Activity(WorkingDay day, Project project, long durationSeconds, LocalTime start, String notes,
             java.util.UUID uuid, Origin origin) {
        super(uuid);
        this.origin = java.util.Objects.requireNonNull(origin);
        this.day = day;
        this.project = project;
        replace(durationSeconds, start, notes);
    }

    void reassign(Project target) { project = target; }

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
    public String getTicketNumbers() { return ticketNumbers; }
    List<String> numbers() { return BusinessKeys.parse(ticketNumbers); }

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

    @Action(semantics = SemanticsOf.NON_IDEMPOTENT_ARE_YOU_SURE)
    public WorkingDay remove() {
        day.remove(this);
        return day;
    }

    public String validateAddTicket(Ticket ticket) {
        if (ticket == null) return "Choose a ticket";
        if (!project.getClient().getCode().equals(ticket.getClient().getCode()))
            return "Choose a ticket for " + project.getClient().getName();
        return numbers().contains(ticket.getNumber()) ? "Ticket already linked" : null;
    }

    @Action public Activity addTicket(Ticket ticket) {
        var problem = validateAddTicket(ticket);
        if (problem != null) throw new IllegalArgumentException(problem);
        var service = catalogue != null ? catalogue : day.catalogue;
        if (service != null) service.lockForAttachment(ticket);
        var next = new ArrayList<>(numbers());
        next.add(ticket.getNumber());
        day.changed(this);
        ticketNumbers = BusinessKeys.format(next);
        return this;
    }

    void replaceTickets(List<Ticket> tickets) {
        for (var ticket : tickets)
            if (!ticket.getClient().getCode().equals(project.getClient().getCode()))
                throw new IllegalArgumentException("Incompatible ticket");
        ticketNumbers = BusinessKeys.format(tickets.stream().map(Ticket::getNumber).toList());
    }

    @Action public Activity removeTicket(String number) {
        var next = new ArrayList<>(numbers());
        if (!next.remove(number)) throw new IllegalArgumentException("Ticket missing");
        day.changed(this);
        ticketNumbers = BusinessKeys.format(next);
        return this;
    }
    public List<String> choices0RemoveTicket() { return numbers(); }

    @Action public WorkingDay moveTicket(String number, Activity destination) {
        if (!day.getActivities().contains(destination) || !numbers().contains(number)
                || destination.numbers().contains(number)
                || !project.getClient().getCode().equals(destination.project.getClient().getCode()))
            throw new IllegalArgumentException("Choose another compatible activity on this day");
        var next = new ArrayList<>(destination.numbers());
        next.add(number);
        removeTicket(number);
        destination.ticketNumbers = BusinessKeys.format(next);
        return day;
    }
    public List<String> choices0MoveTicket() { return numbers(); }
    public List<Activity> choices1MoveTicket(String number) {
        return day.getActivities().stream().filter(a -> a != this && a.project.getClient().equals(project.getClient())
                && (number == null || !a.numbers().contains(number))).toList();
    }

    public String getExportStatus() {
        if (project.getClient().getTicketPolicy() == Client.TicketPolicy.OPTIONAL) return "Ready";
        if (ticketNumbers.isEmpty()) return "Missing work item";
        return numbers().size() == 1 ? "Ready" : "Multiple work items";
    }
}
