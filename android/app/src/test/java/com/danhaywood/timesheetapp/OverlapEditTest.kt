package com.danhaywood.timesheetapp

import org.junit.Assert.*
import org.junit.Test

class OverlapEditTest {
    private val a = Allocation(Project.Alpha, 540, 630, origin = ActivityOrigin.WEB)
    private val b = Allocation(Project.Beta, 600, 660)
    private val c = Allocation(Project.Gamma, 675, 720)
    private val day = TimelineDay(listOf(a,b,c))

    @Test fun resolveWithoutTransfer() {
        assertNotNull(day.save(b.copy(start = 630, end = 690)))
        assertNotNull(day.save(b.copy(start = 585)))
        assertNull(day.save(b.copy(description = "Corrected")))
        assertNull(day.save(b.copy(start = 615)))
        assertNull(day.save(b.copy(start = 630)))
        day.undo()
        assertEquals(615, day.entries[1].start)
        day.redo()
        assertEquals(630, day.entries[1].start)
        day.delete(a)
        assertEquals(listOf(b.copy(start = 630), c), day.entries)
    }

    @Test fun boundaryChecksBothParticipants() {
        val next = c.copy(start = 660)
        val short = Allocation(Project.Admin, 660, 675)
        val original = listOf(a,b,next,short)
        val timeline = TimelineDay(original)
        val move = Handover(b,next,675)
        assertNotNull(timeline.problem(move))
        assertNotNull(timeline.save(move))
        assertEquals(original,timeline.entries)
        assertFalse(timeline.canUndo)
    }

    @Test fun nestedWorkDoesNotCreateAGap() {
        val outer = a.copy(end = 720)
        val later = c.copy(start = 780, end = 840)
        val timeline = TimelineDay(listOf(outer,b,later))
        assertNull(timeline.gap(675))
        assertEquals(TimeRange(720,780),timeline.gap(735))
        assertEquals(720,AllocationDraft(later,timeline.entries).lower)
        assertTrue(AllocationDraft(b,timeline.entries).lower <= b.start)
        assertNotNull(timeline.problem(TimeRange(675,690)))
    }
}
