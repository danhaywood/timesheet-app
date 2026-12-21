package com.danhaywood.timesheetapp;

import java.math.BigDecimal;
import java.time.LocalTime;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.*;

class BookingTimeTest {
    @Test void convertsWithoutRoundingInput() {
        assertThat(BookingTime.seconds(new BigDecimal("0.01"))).isEqualTo(36);
        assertThatIllegalArgumentException().isThrownBy(() -> BookingTime.seconds(new BigDecimal("0.011")));
        int seconds = BookingTime.interval(LocalTime.of(5, 55), LocalTime.of(9, 30));
        assertThat(seconds).isEqualTo(215 * 60);
        assertThat(BookingTime.hours(seconds)).isEqualByComparingTo("3.58");
    }

    @Test void acceptsMidnightAsEndOfDayButRejectsOvernightAndPartialMinutes() {
        var start = LocalTime.of(23, 59);
        assertThat(BookingTime.interval(start, LocalTime.MIDNIGHT)).isEqualTo(60);
        assertThatIllegalArgumentException().isThrownBy(() -> BookingTime.interval(start, LocalTime.NOON));
        assertThatIllegalArgumentException().isThrownBy(() -> BookingTime.interval(start.plusNanos(1), LocalTime.MIDNIGHT));
    }
}
