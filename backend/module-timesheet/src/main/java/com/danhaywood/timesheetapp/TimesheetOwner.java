package com.danhaywood.timesheetapp;

import java.math.BigDecimal;
import java.time.LocalTime;
import java.util.List;

import jakarta.inject.Inject;
import jakarta.inject.Named;
import org.apache.causeway.applib.services.repository.RepositoryService;
import org.apache.causeway.applib.annotation.Parameter;
import jakarta.persistence.*;
import org.apache.causeway.applib.annotation.*;

@Entity
@DomainObjectLayout(cssClassFa = "fa-user")
@Named("timesheet.TimesheetOwner")
@DomainObject(bounding = Bounding.BOUNDED)
public class TimesheetOwner extends RecordBase {
    @Column(nullable = false)
    private String name;
    @Column(nullable = false, unique = true)
    private String nameKey;
    @Column(unique = true)
    private String login;
    @Column(name = "tailscale_login", unique = true)
    private String tailscaleLogin;
    private boolean active = true;
    @Column(name = "catalogue_writes", nullable = false)
    private boolean catalogueWrites;

    public boolean isCatalogueWrites() { return catalogueWrites; }

    @Action(semantics = SemanticsOf.NON_IDEMPOTENT_ARE_YOU_SURE)
    public TimesheetOwner grantCatalogueWrites() {
        if (!active || tailscaleLogin == null) throw new IllegalArgumentException("Bind an active owner first");
        catalogueWrites = true;
        return this;
    }
    public boolean hideGrantCatalogueWrites() { return catalogueWrites || !active || tailscaleLogin == null; }

    @Action public TimesheetOwner revokeCatalogueWrites() {
        catalogueWrites = false;
        return this;
    }
    public boolean hideRevokeCatalogueWrites() { return !catalogueWrites; }

    @Column(name = "activity_writes", nullable = false)
    private boolean activityWrites;

    public boolean isActivityWrites() { return activityWrites; }

    @Action(semantics = SemanticsOf.NON_IDEMPOTENT_ARE_YOU_SURE)
    public TimesheetOwner grantActivityWrites() {
        if (!active || tailscaleLogin == null) throw new IllegalArgumentException("Bind an active owner first");
        activityWrites = true;
        return this;
    }
    public boolean hideGrantActivityWrites() { return activityWrites || !active || tailscaleLogin == null; }

    @Action public TimesheetOwner revokeActivityWrites() {
        activityWrites = false;
        return this;
    }
    public boolean hideRevokeActivityWrites() { return !activityWrites; }
    @Column(name = "records_times", nullable = false, updatable = false)
    private boolean recordsTimes;

    public boolean isRecordsTimes() { return recordsTimes; }
    // Null selects whole minutes, which cannot be expressed in hundredths of an hour.
    @Column(precision = 6, scale = 2)
    private BigDecimal bookingIncrement;

    @Inject @Transient RepositoryService repository;

    protected TimesheetOwner() {}

    TimesheetOwner(String name, BigDecimal increment, boolean recordsTimes) {
        this.recordsTimes = recordsTimes;
        this.name = name(name);
        this.nameKey = key(name);
        if (increment == null || increment.compareTo(BigDecimal.valueOf(10000)) >= 0)
            throw new IllegalArgumentException("Enter an increment below 10000 hours");
        bookingIncrement = BookingTime.hours(BookingTime.seconds(increment));
    }

    static TimesheetOwner wholeMinutes(String name, boolean recordsTimes) {
        var owner = new TimesheetOwner();
        owner.recordsTimes = recordsTimes;
        owner.name = name(name);
        owner.nameKey = key(name);
        return owner;
    }

    @Title public String getName() { return name; }
    public String getLogin() { return login; }

    @Action public TimesheetOwner assignLogin(@Parameter(optionality = Optionality.OPTIONAL) String login) {
        this.login = login == null || login.isBlank() ? null : required(login);
        return this;
    }
    public String validateAssignLogin(String login) {
        if (login == null || login.isBlank()) return null;
        return repository.allInstances(TimesheetOwner.class).stream()
                .anyMatch(o -> !o.getUuid().equals(getUuid()) && required(login).equals(o.getLogin()))
                ? "This login is already assigned to another owner." : null;
    }
    public String default0AssignLogin() { return login; }

    @PropertyLayout(hidden = Where.ALL_TABLES)
    public String getTailscaleLogin() { return tailscaleLogin; }

    static boolean validEmail(String email) {
        return email != null && email.length() <= 254 && email.matches("[A-Za-z0-9._+%-]+@[A-Za-z0-9.-]+[.][A-Za-z]{2,}");
    }

    @Action public TimesheetOwner assignTailscaleLogin(
            @Parameter(optionality = Optionality.OPTIONAL) String email) {
        if (email != null && !email.isBlank() && !validEmail(email))
            throw new IllegalArgumentException("Enter the exact Tailscale email");
        if (!java.util.Objects.equals(tailscaleLogin, email)) catalogueWrites = activityWrites = false;
        tailscaleLogin = email == null || email.isBlank() ? null : email;
        return this;
    }

    public String default0AssignTailscaleLogin() { return tailscaleLogin; }

    public String validateAssignTailscaleLogin(String email) {
        if (email == null || email.isBlank()) return null;
        if (!validEmail(email)) return "Enter the exact Tailscale email";
        return repository.allInstances(TimesheetOwner.class).stream()
                .anyMatch(o -> !o.getUuid().equals(getUuid()) && email.equals(o.getTailscaleLogin()))
                ? "This Tailscale email is already assigned." : null;
    }

    static TimesheetOwner preferred(List<TimesheetOwner> owners, String login) {
        if (owners.isEmpty()) return null;
        var active = owners.stream().filter(TimesheetOwner::isActive).toList();
        if (active.isEmpty()) return owners.getFirst();
        return active.stream().filter(o -> login != null && login.equals(o.getLogin()))
                .findFirst().orElse(active.getFirst());
    }

    public BigDecimal getBookingIncrement() { return bookingIncrement; }
    public boolean isActive() { return active; }
    @Action public TimesheetOwner toggleActive() {
        active = !active;
        if (!active) catalogueWrites = activityWrites = false;
        return this;
    }

    public boolean isWholeMinutes() { return bookingIncrement == null; }

    long incrementSeconds() {
        return isWholeMinutes() ? 60 : BookingTime.seconds(bookingIncrement);
    }

    long decimalSeconds(BigDecimal hours) {
        if (isWholeMinutes()) throw new IllegalArgumentException("Use whole minutes");
        return checkSeconds(BookingTime.seconds(hours));
    }

    long minuteSeconds(int minutes) {
        if (!isWholeMinutes()) throw new IllegalArgumentException("Use decimal hours");
        return checkSeconds(minutes * 60L);
    }

    long minuteBooking(LocalTime start, LocalTime end, Integer unscheduledMinutes) {
        if (unscheduledMinutes != null) {
            if (start != null || end != null)
                throw new IllegalArgumentException("Enter either both times or unscheduled minutes");
            return minuteSeconds(unscheduledMinutes);
        }
        return minuteSeconds(BookingTime.interval(start, end) / 60);
    }

    long checkSeconds(long seconds) {
        if (seconds <= 0 || seconds % incrementSeconds() != 0)
            throw new IllegalArgumentException(isWholeMinutes() ? "Use positive whole minutes"
                    : "Use positive increments of " + bookingIncrement + " hours");
        return seconds;
    }

    private List<WorkingDay> dependents() {
        return repository.allInstances(WorkingDay.class).stream()
                .filter(item -> item.getOwner().getUuid().equals(getUuid())).toList();
    }

    public boolean hide0Delete() { return dependents().isEmpty(); }

    public String validateDelete(boolean removeRelatedDataAlso) {
        return removeRelatedDataAlso || hide0Delete() ? null
                : "This owner has related data. Confirm removal of its working days, activities and their ticket links.";
    }

    @Action(semantics = SemanticsOf.NON_IDEMPOTENT_ARE_YOU_SURE)
    public void delete(@ParameterLayout(named = "Remove related data also?",
            describedAs = "Also delete this owner's working days, activities and their ticket links.") boolean removeRelatedDataAlso) {
        var children = dependents();
        if (!removeRelatedDataAlso && !children.isEmpty())
            throw new IllegalArgumentException("Remove related data first.");
        for (var item : children) repository.remove(item);
        repository.removeAndFlush(this);
    }
}
