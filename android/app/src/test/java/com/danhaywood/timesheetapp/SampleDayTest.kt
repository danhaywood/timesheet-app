package com.danhaywood.timesheetapp

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SampleDayTest {
    @Test
    fun sampleCoversSixProjectsInOrderWithQuarterHourBreaks() {
        val entries = SampleDay.entries
        assertEquals(8, entries.size)
        assertEquals(6, Project.entries.size)
        assertEquals(Project.entries.toSet(), entries.map { it.project }.toSet())
        entries.forEach {
            assertTrue(it.start >= GridHours.start && it.start < it.end && it.end <= GridHours.end)
            assertEquals(0, it.start % 15)
            assertEquals(0, it.end % 15)
        }
        val gaps = entries.zipWithNext().mapNotNull { (left, right) ->
            assertTrue(left.end <= right.start)
            if (left.end == right.start) null else time(left.end) to time(right.start)
        }
        assertEquals(listOf("10:00" to "10:15", "12:15" to "12:30"), gaps)
    }
}
