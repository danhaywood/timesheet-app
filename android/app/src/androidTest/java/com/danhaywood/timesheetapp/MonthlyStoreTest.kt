package com.danhaywood.timesheetapp

import androidx.test.platform.app.InstrumentationRegistry
import java.time.LocalDate
import java.time.YearMonth
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Test

class MonthlyStoreTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val name = "totals-${UUID.randomUUID()}.db"
    private var db = TimesheetDatabase.open(context, name)
    private var store = RoomDayStore(db)

    @After fun cleanup() {
        db.close()
        context.deleteDatabase(name)
    }

    private suspend fun report(month: String) = MonthlyTotals(store.totals(YearMonth.parse(month)).first())

    private suspend fun record(date: String, vararg entries: Allocation) {
        store.save(store.observe(LocalDate.parse(date)).first(), entries.toList())
    }

    @Test fun monthBoundariesReassignmentAndRestart() = runBlocking {
        record("2028-01-31", Allocation(Project.Alpha, 1425, 1440))
        record("2028-02-01", Allocation(Project.Alpha, 540, 600), Allocation(Project.Alpha, 615, 660))
        record("2028-02-20", Allocation(Project.Alpha, 540, 570))
        record("2028-02-29", Allocation(Project.Domestic, 1425, 1440))
        record("2028-03-01", Allocation(Project.Alpha, 300, 330))
        assertTrue(report("2028-02").clients.isEmpty())
        val atlas = Project.Alpha.copy(name = "Atlas", active = false, client = "Acme")
        store.saveProject(Project.Alpha, atlas)
        store.saveProject(Project.Domestic, Project.Domestic.copy(client = "Other"))
        db.close()
        db = TimesheetDatabase.open(context, name)
        store = RoomDayStore(db)
        val feb = report("2028-02")
        assertEquals(150, feb.recordedMinutes)
        assertEquals(listOf(135, 15), feb.clients.map { it.minutes })
        assertEquals("Atlas", feb.projects.first().name)
        assertFalse(feb.projects.first().active)
        assertEquals(30, report("2028-03").clientMinutes)
        assertEquals(15, report("2028-01").recordedMinutes)
        val moved = atlas.copy(client = "Other")
        store.saveProject(atlas, moved)
        assertEquals(150, report("2028-02").clients.single().minutes)
        assertEquals("Other", report("2028-03").clients.single().name)
        store.saveProject(moved, moved.copy(client = null))
        assertEquals(15, report("2028-02").clientMinutes)
        assertEquals(150, report("2028-02").recordedMinutes)
        assertEquals(0, report("2028-03").clientMinutes)
    }

    @Test fun transferUndoAndRollBack() = runBlocking {
        val a = Project.Alpha.copy(client = "Acme")
        val b = Project.Beta.copy(client = "Northwind")
        store.saveProject(Project.Alpha, a)
        store.saveProject(Project.Beta, b)
        val entry = Allocation(a, 540, 570)
        record("2026-12-01", entry)
        val date = LocalDate.of(2026, 12, 1)
        val before = store.observe(date).first()
        val result = runCatching { store.save(before, listOf(entry, Allocation(b, 555, 600))) }
        assertTrue(result.isFailure)
        assertEquals(30, report("2026-12").clientMinutes)
        store.save(before, listOf(entry.copy(project = b)))
        val changed = report("2026-12")
        assertEquals("Northwind", changed.clients.single().name)
        assertEquals(30, changed.recordedMinutes)
        store.restore(store.observe(date).first(), before.entries)
        assertEquals("Acme", report("2026-12").clients.single().name)
        assertEquals(30, report("2026-12").recordedMinutes)
    }
}
