package timesheet

import kotlin.test.*
import timesheet.shared.EntryBase

class DayLayoutTest {
    private fun row(id: String, start: Int?, seconds: Long = 3600) =
        EntryBase(id, 1, id, start, seconds, null, "Ready", emptyList())

    @Test fun crossClientAndExcludedWork() {
        val rows = listOf(row("DSP", 36000), row("ECP", 37800), row("Home", 41400), row("Seb", null))
        val day = DayLayout(rows, mapOf("ECP" to "ANDROID"))
        assertEquals(14400L, day.booked)
        assertEquals(9000L, day.distinct)
        assertEquals(1800L, day.excess)
        assertEquals(Lane(0, 2), day.lane("ECP"))
        assertEquals(Lane(0, 1), day.lane("Home"))
        assertEquals(listOf(Span(37800,39600)), day.warnings("DSP"))
        assertTrue(day.warnings("Seb").isEmpty())
        assertEquals(900L, DayLayout(rows + row("extra", 44100, 900), emptyMap()).excess - day.excess)
    }

    @Test fun chainsAndNestedRowsAreStable() {
        val rows = listOf(row("a", 80000), row("b", 82000, 60), row("c", 82000, 60),
            row("d", 83500, 2900), row("e", 85000, 1400))
        val day = DayLayout(rows, emptyMap())
        val reverse = DayLayout(rows.reversed(), emptyMap())
        for (row in rows) assertEquals(day.lane(row.id), reverse.lane(row.id))
        assertEquals(listOf(0,1,2,1,0), rows.map { day.lane(it.id).index })
        assertTrue(rows.all { day.lane(it.id).count == 3 })
        assertEquals(listOf(Span(82000,82060), Span(83500,83600)), day.warnings("a"))
        assertEquals(6400L, day.distinct)
        assertEquals(1620L, day.excess)
    }

    @Test fun tripleCoverageCountsExcessTwice() {
        val day = DayLayout(listOf("a","b","c").map { row(it, 0) }, emptyMap())
        assertEquals(7200L, day.excess)
        assertEquals(3600L, day.distinct)
        assertEquals(listOf(Span(0,3600)), day.warnings("c"))
        assertEquals(0L, DayLayout(listOf(row("duration", null)), emptyMap()).distinct)
    }
}
