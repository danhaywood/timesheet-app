package com.danhaywood.timesheetapp;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalTime;

/** Exact seconds for storage and arithmetic. Decimal hours are rounded only for display. */
final class BookingTime {
    private static final BigDecimal SECONDS_PER_HOUR = BigDecimal.valueOf(3600);
    static final int END_OF_DAY = 86400;

    private BookingTime() {}

    static long seconds(BigDecimal hours) {
        if (hours == null || hours.signum() <= 0 || hours.stripTrailingZeros().scale() > 2)
            throw new IllegalArgumentException("Use positive hours with up to two decimal places");
        try {
            return hours.multiply(SECONDS_PER_HOUR).longValueExact();
        } catch (ArithmeticException ex) {
            throw new IllegalArgumentException("Duration too large", ex);
        }
    }

    static BigDecimal hours(long seconds) {
        return BigDecimal.valueOf(seconds).divide(SECONDS_PER_HOUR, 2, RoundingMode.HALF_UP);
    }

    static int interval(LocalTime start, LocalTime end) {
        if (start == null || end == null || start.getSecond() != 0 || end.getSecond() != 0
                || start.getNano() != 0 || end.getNano() != 0)
            throw new IllegalArgumentException("Enter start and end in whole minutes");
        int until = end.equals(LocalTime.MIDNIGHT) ? END_OF_DAY : end.toSecondOfDay();
        if (until <= start.toSecondOfDay())
            throw new IllegalArgumentException("End must follow start on the same day");
        return until - start.toSecondOfDay();
    }
}
