package com.danhaywood.timesheetapp

import androidx.test.platform.app.InstrumentationRegistry
import java.time.LocalDate
import java.time.YearMonth
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.produceIn
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.*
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

    @Test fun reverseFourEditsAcrossReportsAndReopen() = runBlocking {
        val date = LocalDate.of(2026, 11, 2)
        val scope = CoroutineScope(Dispatchers.Main.immediate)
        val screen = WorkingTimeline(store, scope)
        suspend fun ready() = withContext(Dispatchers.Main) {
            withTimeout(5000) { while (!screen.editable) delay(10) }
            checkNotNull(screen.day)
        }
        suspend fun edit(action: TimelineDay.() -> Unit) {
            val day = ready()
            withContext(Dispatchers.Main) { day.action() }
            ready()
        }
        try {
            withContext(Dispatchers.Main) { screen.start(); screen.select(date) }
            val projects = ready().projects.associateBy { it.name }
            val first = Allocation(projects.getValue("TDA1"), 540, 555)
            val hour = first.copy(end = 600)
            val noted = hour.copy(description = "Review")
            for (entry in listOf(first, hour, noted)) edit { save(entry) }
            edit { delete(noted) }
            for (expected in listOf(noted, hour, first, null)) {
                edit { undo() }
                assertEquals(listOfNotNull(expected), store.observe(date).first().entries)
                assertEquals(expected?.let { it.end - it.start } ?: 0, report("2026-11").clientMinutes)
            }
            assertFalse(ready().canUndo)
            for (expected in listOf(first, hour, noted, null)) {
                edit { redo() }
                assertEquals(listOfNotNull(expected), store.observe(date).first().entries)
                assertEquals(expected?.let { it.end - it.start } ?: 0, report("2026-11").clientMinutes)
            }
            assertFalse(ready().canRedo)
            edit { save(hour) }
            val revised = hour.copy(start = 525, end = 630, project = projects.getValue("CAUSEWAY"),
                description = "Design")
            edit { save(revised) }
            assertEquals("HAL", report("2026-11").clients.single().name)
            assertEquals(105, report("2026-11").clientMinutes)
            edit { undo() }
            assertEquals(listOf(hour), store.observe(date).first().entries)
            edit { redo() }
            assertEquals("CAUSEWAY", report("2026-11").clients.single().projects.single().name)
            assertEquals("HAL", report("2026-11").clients.single().name)
            assertEquals(105, report("2026-11").recordedMinutes)
            edit { undo() }
            edit { undo() }
        } finally {
            withContext(Dispatchers.Main) { screen.stop() }
            scope.coroutineContext.job.cancelAndJoin()
        }
        db.close()
        db = TimesheetDatabase.open(context, name)
        store = RoomDayStore(db)
        assertTrue(store.observe(date).first().entries.isEmpty())
        assertEquals(0, report("2026-11").recordedMinutes)
    }

    @Test fun reportByStableClientAcrossBothMonths() = runBlocking {
        val initial = store.observe(LocalDate.of(2026, 11, 1)).first()
        assertTrue(initial.entries.isEmpty())
        assertEquals(listOf("DSP", "ECP", "HAL", "Home"), initial.clients.map { it.name })
        val fixture = initial.projects.associateBy { it.name }
        assertEquals(listOf("TDA1", "TDA2", "BA-CM (MNT)", "BA_CM (ADM)", "BA-CP-EINVFR",
            "BA-CP-GRANIM", "BA-CS (INCIDENTS)", "BA-M-ESTUIX", "DP-CM-PFMAIN", "DP-CP-UPGDT",
            "HAL ADMIN", "CAUSEWAY", "DOMESTIC"), initial.projects.map { it.name })
        assertEquals(mapOf("DSP" to 2, "ECP" to 8, "HAL" to 2, "Home" to 1),
            initial.projects.groupingBy { it.client!!.name }.eachCount())
        assertEquals(13, fixture.size)
        assertEquals(2, fixture.keys.count { it in setOf("BA-CM (MNT)", "BA_CM (ADM)") })
        val dsp = fixture.getValue("TDA1").client!!
        val home = fixture.getValue("DOMESTIC").client!!
        val months = listOf("2026-11", "2026-12")
        for (month in months) {
            record("$month-01", Allocation(fixture.getValue("TDA1"), 540, 600),
                Allocation(fixture.getValue("TDA2"), 600, 645),
                Allocation(fixture.getValue("DOMESTIC"), 645, 675))
        }
        val live = store.totals(YearMonth.parse(months.first())).produceIn(this)
        try {
            withTimeout(5000) {
                assertEquals("DSP", MonthlyTotals(live.receive()).clients.single().name)
                store.saveClient(dsp, dsp.copy(name = "DSP Consulting"))
                assertEquals("DSP Consulting", MonthlyTotals(live.receive()).clients.single().name)
            }
        } finally {
            live.cancel()
        }
        for (month in months) {
            val totals = report(month)
            assertEquals("DSP Consulting", totals.clients.single().name)
            assertEquals(listOf("TDA1", "TDA2"), totals.clients.single().projects.map { it.name })
            assertEquals(105, totals.clientMinutes)
            assertEquals(135, totals.recordedMinutes)
            assertNotNull(totals.omissions)
        }
        store.saveClient(home, home.copy(included = true))
        for (month in months) {
            assertEquals(135, report(month).clientMinutes)
            assertNull(report(month).omissions)
        }
    }

    @Test fun monthBoundariesPermanentAssignmentAndRestart() = runBlocking {
        db.seedLegacy()
        record("2028-01-31", Allocation(Project.Alpha, 1425, 1440))
        record("2028-02-01", Allocation(Project.Alpha, 540, 600), Allocation(Project.Alpha, 615, 660))
        record("2028-02-20", Allocation(Project.Alpha, 540, 570))
        record("2028-02-29", Allocation(Project.Domestic, 1425, 1440))
        record("2028-03-01", Allocation(Project.Alpha, 300, 330))
        assertTrue(report("2028-02").clients.isEmpty())
        val other = store.addClient("Other")
        val atlas = Project.Alpha.copy(name = "ATLAS", active = false, client = store.addClient("Acme"))
        store.saveProject(Project.Alpha, atlas)
        store.saveProject(Project.Domestic, Project.Domestic.copy(client = other))
        db.close()
        db = TimesheetDatabase.open(context, name)
        store = RoomDayStore(db)
        val feb = report("2028-02")
        assertEquals(150, feb.recordedMinutes)
        assertEquals(listOf(135, 15), feb.clients.map { it.minutes })
        assertEquals("ATLAS", feb.projects.first().name)
        assertFalse(feb.projects.first().active)
        assertEquals(30, report("2028-03").clientMinutes)
        assertEquals(15, report("2028-01").recordedMinutes)
        assertTrue(runCatching { store.saveProject(atlas, atlas.copy(client = other)) }.isFailure)
        assertEquals("Acme", report("2028-03").clients.single().name)
        assertTrue(runCatching { store.saveProject(atlas, atlas.copy(client = null)) }.isFailure)
        val acme = requireNotNull(atlas.client)
        store.saveClient(acme, acme.copy(included = false))
        assertEquals(15, report("2028-02").clientMinutes)
        assertEquals(150, report("2028-02").recordedMinutes)
        assertEquals(0, report("2028-03").clientMinutes)
    }

    @Test fun transferUndoAndRollBack() = runBlocking {
        db.seedLegacy()
        val a = Project.Alpha.normalised().copy(client = store.addClient("Acme"))
        val b = Project.Beta.normalised().copy(client = store.addClient("Northwind"))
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
