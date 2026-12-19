package com.danhaywood.timesheetapp

import org.junit.Assert.*
import org.junit.Test

class TimelineDayTest {
    private val day = TimelineDay()
    private val admin = day.entries.single { it.project == Project.Admin }
    private val axis = TimeAxis(52.5f, 37)

    @Test
    fun moveEditDeleteAndReuseSlot() {
        val moved = admin.drag(DragPart.Move, axis, 420f)
        assertEquals(admin.copy(start = 735, end = 750), moved)
        assertNull(day.save(moved))
        assertEquals(8, day.entries.size)
        assertEquals(moved, day.entries[3])
        val edited = moved.copy(project = Project.Gamma, description = "Follow-up")
        assertNull(day.save(edited))
        assertEquals(edited, day.entries.single { it.id == admin.id })
        day.delete(edited)
        val replacement = Allocation(Project.Admin, 735, 750)
        assertNotEquals(edited.id, replacement.id)
        assertNull(day.save(replacement))
        assertEquals(replacement, day.entries[3])
        assertEquals(SampleDay.entries, TimelineDay().entries)
    }

    @Test
    fun validatePreviewAndReleaseAgainstCurrentNeighbours() {
        val alpha = Allocation(Project.Alpha, 735, 750)
        assertNull(day.save(alpha))
        val extension = alpha.drag(DragPart.End, axis, 52f)
        assertEquals("Overlaps Domestic", day.problem(extension))
        assertEquals(day.problem(extension), day.save(extension))
        val domestic = day.entries.single { it.project == Project.Domestic }
        assertNull(day.save(domestic.drag(DragPart.Start, axis, 53f)))
        assertNull(day.save(extension))
        assertEquals(765, extension.end)
        assertEquals(9, day.entries.size)
    }

    @Test
    fun movesAcrossMidnightCanBePreviewedButNeverSaved() {
        val original = day.entries
        val late = admin.copy(start = 1065, end = 1455)
        val early = admin.copy(start = -15, end = 495)
        assertEquals("17:45–00:15 (+1d)", late.timeRange)
        assertEquals("23:45 (−1d)–08:15", early.timeRange)
        for (candidate in listOf(early, late, late.copy(end = 1440))) {
            assertEquals("Outside 08:00–18:00", day.save(candidate))
            assertSame(original, day.entries)
        }
    }

    @Test
    fun invalidChangesAreAtomic() {
        val initial = day.entries
        for ((start, end) in listOf(465 to 480, 1080 to 1095, 615 to 615, 615 to 600,
            601 to 616, 540 to 555, 480 to 1080)) {
            val invalid = admin.copy(start = start, end = end)
            assertNotNull(day.problem(invalid))
            assertNotNull(day.save(invalid))
            assertSame(initial, day.entries)
        }
        assertNull(day.save(Allocation(Project.Beta, 480, 495)))
        assertNull(day.save(Allocation(Project.Gamma, 1065, 1080)))
    }

    @Test
    fun slotUsesScrolledCoordinatesAndSnapUsesRoundedBoundaries() {
        for (scale in listOf(axis, TimeAxis(126f, 37))) {
            assertNull(scale.slotAt(36f, 0))
            assertNull(scale.slotAt(scale.y(1080).toFloat(), 0))
            for (minute in 480 until 1080 step 15) {
                val top = scale.y(minute)
                val span = scale.y(minute + 15) - top
                assertEquals(minute, scale.slotAt(12f, top - 12))
                assertEquals(minute, scale.slotAt(span - 0.1f, top))
                assertEquals(minute, scale.snap(minute, span / 2f - 0.1f))
                assertEquals(minute + 15, scale.snap(minute, span / 2f))
                assertEquals(minute + 15, scale.snap(minute + 15, -span / 2f))
            }
        }
    }
}
