package com.danhaywood.timesheetapp;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

import jakarta.inject.Named;
import jakarta.persistence.*;
import org.apache.causeway.applib.annotation.*;
import org.apache.causeway.applib.annotation.Parameter;

@Entity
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

    protected WorkingDay() {}

    WorkingDay(TimesheetOwner owner, LocalDate date) {
        this.owner = Objects.requireNonNull(owner);
        this.date = Objects.requireNonNull(date);
        if (!owner.isActive()) throw new IllegalArgumentException("Owner is inactive");
    }

    public String title() { return owner.getName() + " / " + date; }
    public TimesheetOwner getOwner() { return owner; }
    public LocalDate getDate() { return date; }
    public List<Activity> getActivities() {
        return activities.stream().sorted(Comparator.comparing(Activity::getStartTime,
                Comparator.nullsLast(Comparator.naturalOrder()))).toList();
    }
    public BigDecimal getTotalHours() {
        return activities.stream().map(Activity::getHours).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    @Action(semantics = SemanticsOf.SAFE)
    public BigDecimal projectHours(Project project) {
        return activities.stream().filter(a -> a.getProject().getUuid().equals(project.getUuid()))
                .map(Activity::getHours).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    @Action(semantics = SemanticsOf.SAFE)
    public BigDecimal clientHours(Client client) {
        if (!client.isIncluded()) return BigDecimal.ZERO;
        return activities.stream().filter(a -> a.getProject().getClient().getUuid().equals(client.getUuid()))
                .map(Activity::getHours).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    @Action
    public WorkingDay record(Project project, BigDecimal hours,
            @Parameter(optionality = Optionality.OPTIONAL) LocalTime startTime,
            @Parameter(optionality = Optionality.OPTIONAL, maxLength = 2000) String notes) {
        if (!owner.isActive() || !project.isActive()) throw new IllegalArgumentException("Owner or project is inactive");
        var duration = checkPlacement(hours, startTime, null);
        activities.add(new Activity(this, project, duration, startTime, notes));
        changes++;
        return this;
    }

    public String validateRecord(Project project, BigDecimal hours, LocalTime startTime, String notes) {
        if (project == null || !owner.isActive() || !project.isActive()) return "Choose an active owner and project";
        return problem(hours, startTime, null);
    }

    String problem(BigDecimal hours, LocalTime start, Activity except) {
        try {
            checkPlacement(hours, start, except);
            return null;
        } catch (IllegalArgumentException ex) {
            return ex.getMessage();
        }
    }

    private BigDecimal checkPlacement(BigDecimal hours, LocalTime start, Activity except) {
        var duration = owner.check(hours);
        if (start == null) return duration;
        int from = checkStart(start);
        if (duration.compareTo(BigDecimal.valueOf(24)) > 0)
            throw new IllegalArgumentException("Activity crosses midnight");
        int until = from + seconds(duration);
        if (until > 86400) throw new IllegalArgumentException("Activity crosses midnight");
        for (var other : activities) {
            if (other == except || other.getStartTime() == null) continue;
            if (from < other.endSecond() && other.getStartTime().toSecondOfDay() < until)
                throw new IllegalArgumentException("Overlaps " + other.getProject().getName());
        }
        return duration;
    }

    private int checkStart(LocalTime start) {
        int second = start.toSecondOfDay();
        if (start.getNano() != 0 || second % seconds(owner.getBookingIncrement()) != 0)
            throw new IllegalArgumentException("Start must align with the owner's booking increment");
        return second;
    }

    static int seconds(BigDecimal hours) { return hours.multiply(BigDecimal.valueOf(3600)).intValueExact(); }

    void changed(Activity activity) {
        if (!activities.contains(activity)) throw new IllegalArgumentException("Activity is outside this day");
        changes++;
    }

    void correct(Activity activity, BigDecimal hours, LocalTime start, String notes) {
        var duration = checkPlacement(hours, start, activity);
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
        var delta = BigDecimal.valueOf(at - left.endSecond()).divide(BigDecimal.valueOf(3600));
        var before = owner.check(left.getHours().add(delta));
        var after = owner.check(right.getHours().subtract(delta));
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
        target.attach(link.getTicket(), link.getAllocatedHours());
        source.detach(link);
    }
}
