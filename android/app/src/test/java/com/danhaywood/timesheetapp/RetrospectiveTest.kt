package com.danhaywood.timesheetapp

import org.junit.Assert.*
import org.junit.Test

class RetrospectiveTest {
    private val day = TimelineDay()
    private val original = day.entries
    private val beta = original[3]
    private val domestic = original[4]

    @Test
    fun selectionIncludesBothSlotsAndRequiresFreeTime() {
        assertEquals(TimeRange(420, 480), TimeRange.slots(465, 420))
        assertEquals(TimeRange(420, 480), TimeRange.slots(420, 465))
        assertNull(day.problem(TimeRange.slots(1425, 1425)))
        assertNotNull(day.problem(TimeRange.slots(600, 735)))
        assertNull(day.gap(420))
        assertNull(day.gap(1200))
        assertNull(day.gap(660))
        assertEquals(TimeRange(735, 750), day.gap(735))
        day.save(beta.copy(end = 660))
        assertEquals(TimeRange(660, 750), day.gap(690))
    }

    @Test
    fun handoverReplacesBothOrNeitherAndUndoRestoresBoth() {
        val pair = Handover(domestic, original[5], 780)
        for (at in listOf(765, 795)) {
            val change = pair.copy(at = at)
            assertNull(day.save(change))
            assertEquals(listOf(change.left, change.right), day.entries.subList(4, 6))
            val changed = day.entries
            assertNotNull(day.save(pair))
            assertSame(changed, day.entries)
            day.undo()
            assertEquals(original, day.entries)
            assertFalse(day.canUndo)
        }
        for (at in listOf(750, 840, 781)) assertNotNull(day.save(pair.copy(at = at)))
        assertNotNull(day.save(Handover(beta, domestic, 735)))
        assertEquals(original, day.entries)
        assertFalse(day.canUndo)
    }

    @Test
    fun undoSkipsInvalidAndUnchangedEdits() {
        val created = Allocation(Project.Gamma, 735, 750)
        for (candidate in listOf(created, beta.copy(start = 645), beta.copy(description = "Test"),
            domestic.copy(start = 735, end = 765))) {
            assertNull(day.save(candidate))
            assertTrue(day.canUndo)
            assertNull(day.save(candidate))
            assertNotNull(day.save(Allocation(Project.Admin, 540, 555)))
            day.undo()
            assertEquals(original, day.entries)
            assertFalse(day.canUndo)
        }
        day.save(created)
        day.delete(beta)
        day.undo()
        assertEquals((original + created).sortedBy { it.start }, day.entries)
        day.undo()
        assertEquals(original, day.entries)
    }

    @Test fun reverseFourEditsAndBranchAfterUndo() {
        val day = TimelineDay(emptyList())
        val first = Allocation(Project.Alpha, 540, 555)
        val hour = first.copy(end = 600)
        val noted = hour.copy(description = "Review")
        listOf(first, hour, noted).forEach { day.save(it) }
        day.delete(noted)
        for (expected in listOf(noted, hour, first)) {
            day.undo()
            assertEquals(listOf(expected), day.entries)
        }
        day.save(first.copy(end = 570))
        day.undo()
        assertEquals(listOf(first), day.entries)
        day.undo()
        assertTrue(day.entries.isEmpty())
        assertFalse(day.canUndo)
    }
}
