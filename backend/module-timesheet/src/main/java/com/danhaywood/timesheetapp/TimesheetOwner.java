package com.danhaywood.timesheetapp;

import java.math.BigDecimal;
import java.time.LocalTime;
import jakarta.inject.Named;
import jakarta.persistence.*;
import org.apache.causeway.applib.annotation.*;

@Entity
@Named("timesheet.TimesheetOwner")
@DomainObject(bounding = Bounding.BOUNDED)
public class TimesheetOwner extends RecordBase {
    private String name;
    private boolean active = true;
    // Null selects whole minutes, which cannot be expressed in hundredths of an hour.
    @Column(precision = 6, scale = 2)
    private BigDecimal bookingIncrement;

    protected TimesheetOwner() {}

    TimesheetOwner(String name, BigDecimal increment) {
        this.name = name(name);
        if (increment == null || increment.compareTo(BigDecimal.valueOf(10000)) >= 0)
            throw new IllegalArgumentException("Enter an increment below 10000 hours");
        bookingIncrement = BookingTime.hours(BookingTime.seconds(increment));
    }

    static TimesheetOwner wholeMinutes(String name) {
        var owner = new TimesheetOwner();
        owner.name = name(name);
        return owner;
    }

    @Title public String getName() { return name; }
    public BigDecimal getBookingIncrement() { return bookingIncrement; }
    public boolean isActive() { return active; }
    @Action public TimesheetOwner toggleActive() {
        active = !active;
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
}
