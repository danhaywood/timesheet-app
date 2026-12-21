package com.danhaywood.timesheetapp;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

import jakarta.inject.Inject;
import jakarta.inject.Named;
import jakarta.persistence.*;
import org.apache.causeway.applib.annotation.*;
import org.apache.causeway.applib.annotation.Parameter;

@Entity
@DomainObjectLayout(cssClassFa = "fa-calendar")
@Table(uniqueConstraints = @UniqueConstraint(columnNames = {"owner_id", "work_date"}))
@Named("timesheet.WorkingDay")
@DomainObject
public class WorkingDay extends RecordBase {
    @ManyToOne(optional = false) @JoinColumn(name = "owner_id", updatable = false)
    private TimesheetOwner owner;
    @Column(name = "work_date", nullable = false, updatable = false)
    private LocalDate date;
    @OneToMany(mappedBy = "day", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Activity> activities = new ArrayList<>();

    // Dirty the versioned parent even when only a child or a ticket link changes.
    private long changes;

    @Inject @Transient WorkingDays days;
    @Inject @Transient InvoicingPeriods periods;

    protected WorkingDay() {}

    WorkingDay(TimesheetOwner owner, LocalDate date) {
        this.owner = Objects.requireNonNull(owner);
        this.date = Objects.requireNonNull(date);
        if (!owner.isActive()) throw new IllegalArgumentException("Owner is inactive");
    }

    @Action public WorkingDay previousDay() { return changeDay(date.minusDays(1)); }
    @Action public WorkingDay nextDay() { return changeDay(date.plusDays(1)); }

    @Action public WorkingDay changeDay(LocalDate date) { return days.openDay(owner, date); }
    public LocalDate default0ChangeDay() { return date; }

    @Action public WorkingDay changeOwner(TimesheetOwner owner) { return days.openDay(owner, date); }
    public TimesheetOwner default0ChangeOwner() { return owner; }

    public String title() { return owner.getName() + " / " + date; }
    public TimesheetOwner getOwner() { return owner; }
    public LocalDate getDate() { return date; }

    @PropertyLayout(hidden = Where.ALL_TABLES)
    public InvoicingPeriod getInvoicingPeriod() {
        var matches = getInvoicingPeriods();
        return matches.size() == 1 ? matches.getFirst() : null;
    }

    public boolean hideInvoicingPeriod() { return getInvoicingPeriod() == null; }

    public List<InvoicingPeriod> getInvoicingPeriods() {
        var clients = activities.stream().map(a -> a.getProject().getClient().getUuid()).distinct().toList();
        return clients.isEmpty() ? List.of() : periods.covering(date, clients);
    }

    public boolean hideInvoicingPeriods() { return getInvoicingPeriods().size() < 2; }

    public List<Activity> getActivities() {
        return activities.stream().sorted(Comparator.comparing(Activity::getStartTime,
                Comparator.nullsLast(Comparator.naturalOrder()))).toList();
    }
    public BigDecimal getTotalHours() {
        return BookingTime.hours(activities.stream().mapToLong(Activity::durationSeconds).reduce(0L, Math::addExact));
    }

    @Action(semantics = SemanticsOf.SAFE)
    public BigDecimal projectHours(Project project) {
        return BookingTime.hours(activities.stream().filter(a -> a.getProject().getUuid().equals(project.getUuid()))
                .mapToLong(Activity::durationSeconds).reduce(0L, Math::addExact));
    }

    @Action(semantics = SemanticsOf.SAFE)
    public BigDecimal clientHours(Client client) {
        if (!client.isIncluded()) return BigDecimal.ZERO;
        return BookingTime.hours(activities.stream().filter(a -> a.getProject().getClient().getUuid().equals(client.getUuid()))
                .mapToLong(Activity::durationSeconds).reduce(0L, Math::addExact));
    }

    @Action
    public WorkingDay record(Project project, BigDecimal hours,
            @Parameter(optionality = Optionality.OPTIONAL) LocalTime startTime,
            @Parameter(optionality = Optionality.OPTIONAL, maxLength = 2000) @ParameterLayout(multiLine = 4) String notes) {
        return add(project, owner.decimalSeconds(hours), startTime, notes);
    }

    public boolean hideRecord() { return owner.isWholeMinutes(); }

    @Action public WorkingDay recordMinutes(Project project,
            @Parameter(optionality = Optionality.OPTIONAL) LocalTime startTime,
            @Parameter(optionality = Optionality.OPTIONAL) LocalTime endTime,
            @Parameter(optionality = Optionality.OPTIONAL) Integer unscheduledMinutes,
            @Parameter(optionality = Optionality.OPTIONAL, maxLength = 2000) @ParameterLayout(multiLine = 4) String notes) {
        return add(project, owner.minuteBooking(startTime, endTime, unscheduledMinutes), startTime, notes);
    }
    public boolean hideRecordMinutes() { return !owner.isWholeMinutes(); }
    public String validateRecordMinutes(Project project, LocalTime startTime, LocalTime endTime,
            Integer unscheduledMinutes, String notes) {
        if (project == null || !owner.isActive() || !project.isActive()) return "Choose an active owner and project";
        return minuteProblem(startTime, endTime, unscheduledMinutes, null);
    }

    String minuteProblem(LocalTime start, LocalTime end, Integer minutes, Activity except) {
        try {
            checkPlacement(owner.minuteBooking(start, end, minutes), start, except);
            return null;
        } catch (IllegalArgumentException ex) {
            return ex.getMessage();
        }
    }

    WorkingDay add(Project project, long duration, LocalTime startTime, String notes) {
        addEntry(project, duration, startTime, notes);
        return this;
    }

    Activity addEntry(Project project, long duration, LocalTime startTime, String notes) {
        if (!owner.isActive() || !project.isActive()) throw new IllegalArgumentException("Owner or project is inactive");
        checkPlacement(duration, startTime, null);
        var entry = new Activity(this, project, duration, startTime, notes);
        activities.add(entry);
        changes++;
        return entry;
    }

    public String validateRecord(Project project, BigDecimal hours, LocalTime startTime, String notes) {
        if (project == null || !owner.isActive() || !project.isActive()) return "Choose an active owner and project";
        return problem(hours, startTime, null);
    }

    String problem(BigDecimal hours, LocalTime start, Activity except) {
        try {
            checkPlacement(owner.decimalSeconds(hours), start, except);
            return null;
        } catch (IllegalArgumentException ex) {
            return ex.getMessage();
        }
    }

    private void checkPlacement(long duration, LocalTime start, Activity except) {
        owner.checkSeconds(duration);
        if (start == null) return;
        int from = checkStart(start);
        if (duration > BookingTime.END_OF_DAY - from) throw new IllegalArgumentException("Activity crosses midnight");
        long until = from + duration;
        for (var other : activities) {
            if (other == except || other.getStartTime() == null) continue;
            if (from < other.endSecond() && other.getStartTime().toSecondOfDay() < until)
                throw new IllegalArgumentException("Overlaps " + other.getProject().getName());
        }
    }

    private int checkStart(LocalTime start) {
        int second = start.toSecondOfDay();
        if (start.getNano() != 0 || second % owner.incrementSeconds() != 0)
            throw new IllegalArgumentException("Start must align with the owner's booking increment");
        return second;
    }

    void changed(Activity activity) {
        if (!activities.contains(activity)) throw new IllegalArgumentException("Activity is outside this day");
        changes++;
    }

    void correct(Activity activity, long duration, LocalTime start, String notes) {
        checkPlacement(duration, start, activity);
        changed(activity);
        activity.replace(duration, start, notes);
    }

    void remove(Activity activity) {
        changed(activity);
        activities.remove(activity);
    }

    void adjustBoundary(Activity left, LocalTime boundary) {
        if (left.getStartTime() == null) throw new IllegalArgumentException("Choose a timed activity");
        var right = activities.stream().filter(a -> a.getStartTime() != null &&
                a.getStartTime().toSecondOfDay() == left.endSecond()).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("No adjacent activity"));
        int at = checkStart(boundary);
        if (at <= left.getStartTime().toSecondOfDay() || at >= right.endSecond())
            throw new IllegalArgumentException("Leave at least one increment on each side");
        long before = owner.checkSeconds(at - left.getStartTime().toSecondOfDay());
        long after = owner.checkSeconds(right.endSecond() - at);
        changed(left);
        left.replace(before, left.getStartTime(), left.getNotes());
        right.replace(after, boundary, right.getNotes());
    }

    void transfer(ActivityTicket link, Activity target) {
        var source = link.getActivity();
        if (!activities.contains(target) || !source.getTickets().contains(link))
            throw new IllegalArgumentException("Choose another activity on this day");
        target.checkTicket(link.getTicket());
        changed(source);
        target.attach(link.getTicket(), link.allocatedSeconds());
        source.detach(link);
    }
}
