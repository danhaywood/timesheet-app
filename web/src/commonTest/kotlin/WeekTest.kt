package timesheet

import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class WeekTest {
    private val sunday = LocalDate(2027, 1, 3)
    private val calendar = SampleCalendar(sunday)

    @Test fun crossesNewYearAndReturns() {
        val week = calendar.week(sunday)
        assertEquals(LocalDate(2026, 12, 28), week.first().date)
        assertEquals(sunday, week.last().date)
        for (advance in listOf(-7, 7)) {
            val other = calendar.week(sunday.days(advance))
            assertEquals(week.map { it.date.days(advance) }, other.map { it.date })
            assertTrue(other.all { it.minutes == 0 })
            assertEquals(week, calendar.week(other.first().date.days(-advance)))
        }
    }

    @Test fun countsEachBlockOnce() {
        val days = calendar.week(sunday)
        assertEquals(listOf(270, 360, 270, 300, 270, 90, 0), days.map { it.minutes })
        assertEquals("26h", duration(days.sumOf { it.minutes }))
        assertEquals("13:15", clock(795))
        for (day in days) {
            assertTrue(day.activities.zipWithNext().all { (a, b) -> a.end <= b.start })
            assertTrue(day.activities.all { it.start % 15 == 0 && it.end % 15 == 0 && it.minutes > 0 })
        }
    }
}
