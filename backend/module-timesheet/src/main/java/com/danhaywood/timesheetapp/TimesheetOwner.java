package com.danhaywood.timesheetapp;

import java.math.BigDecimal;
import java.math.RoundingMode;
import jakarta.inject.Named;
import jakarta.persistence.*;
import org.apache.causeway.applib.annotation.*;

@Entity
@Named("timesheet.TimesheetOwner")
@DomainObject(bounding = Bounding.BOUNDED)
public class TimesheetOwner extends RecordBase {
    private String name;
    private boolean active = true;
    @Column(nullable = false, precision = 6, scale = 2)
    private BigDecimal bookingIncrement;

    protected TimesheetOwner() {}

    TimesheetOwner(String name, BigDecimal increment) {
        this.name = name(name);
        bookingIncrement = positive(increment);
    }

    @Title public String getName() { return name; }
    public BigDecimal getBookingIncrement() { return bookingIncrement; }
    public boolean isActive() { return active; }
    @Action public TimesheetOwner toggleActive() {
        active = !active;
        return this;
    }

    private static BigDecimal positive(BigDecimal hours) {
        if (hours == null || hours.signum() <= 0 || hours.stripTrailingZeros().scale() > 2)
            throw new IllegalArgumentException("Use positive hours with up to two decimal places");
        return hours.setScale(2, RoundingMode.UNNECESSARY);
    }

    BigDecimal check(BigDecimal hours) {
        var amount = positive(hours);
        if (amount.remainder(bookingIncrement).signum() != 0)
            throw new IllegalArgumentException("Use increments of " + bookingIncrement + " hours");
        return amount;
    }
}
