package com.danhaywood.timesheetapp

import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

class ProjectRefreshTest {
    @Test fun refreshKeepsUndoAndUsesCurrentProjectMetadata() {
        val entry = Allocation(Project.Alpha, 540, 600, "Meeting")
        val day = TimelineDay(listOf(entry))
        val noted = entry.copy(description = "Updated")
        day.save(noted)
        val reassigned = noted.copy(project = Project.Beta)
        day.save(reassigned)
        val atlas = Project.Alpha.copy(name = "Atlas", argb = Project.Delta.argb, active = false)
        val snapshot = DaySnapshot(LocalDate.now(), listOf(atlas, Project.Beta), listOf(reassigned))
        assertNull(day.refreshed(snapshot.copy(entries = emptyList())))
        val updated = day.refreshed(snapshot)!!
        assertEquals(listOf(Project.Beta), updated.activeProjects)
        assertNotNull(updated.save(entry.copy(project = atlas)))
        assertTrue(updated.canUndo)
        updated.undo()
        assertEquals(noted.copy(project = atlas), updated.entries.single())
        updated.undo()
        assertEquals(listOf(entry.copy(project = atlas)), updated.entries)
        assertFalse(updated.canUndo)
        assertNull(updated.save(updated.entries.single().copy(description = "Review")))
        assertNotNull(updated.save(Allocation(atlas, 600, 615)))
    }
}
