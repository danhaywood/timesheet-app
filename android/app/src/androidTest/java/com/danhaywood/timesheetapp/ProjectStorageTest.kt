package com.danhaywood.timesheetapp

import android.content.Context
import androidx.test.platform.app.InstrumentationRegistry
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import org.junit.After
import org.junit.Assert.*
import org.junit.Test

class ProjectStorageTest {
    private val runner = InstrumentationRegistry.getInstrumentation()
    private val context = runner.targetContext
    private val name = "projects-${UUID.randomUUID()}.db"
    private val date = LocalDate.of(2026, 12, 20)

    @After fun cleanup() {
        context.deleteDatabase(name)
    }

    private suspend fun open(block: suspend (RoomDayStore, TimesheetDatabase) -> Unit) {
        val db = TimesheetDatabase.open(context, name)
        try {
            block(RoomDayStore(db), db)
        } finally {
            db.close()
        }
    }

    @Test fun freshStorePreservesCodesAndReferencesOnRestart() = runBlocking {
        open { store, _ ->
            val day = store.observe(date).first()
            assertEquals(13, day.projects.size)
            val project = day.projects.first()
            store.save(day, listOf(Allocation(project, 540, 600)))
            store.saveProject(project, project.copy(name = "RENAMED"))
        }
        open { store, _ ->
            val day = store.observe(date).first()
            assertEquals("TDA1", day.entries.single().project.code)
            assertEquals("RENAMED", day.entries.single().project.name)
            assertEquals(13, day.projects.size)
        }
    }

    @Test fun protectDirectoryDuringRetriesAndConcurrentWrites() = runBlocking {
        open { store, db ->
            db.clearAllTables()
            val initial = store.observe(date).first()
            assertTrue(initial.projects.isEmpty() && initial.clients.isEmpty() && initial.entries.isEmpty())
            val home = store.addClient("Home", false)
            store.saveClient(null, home)
            assertTrue(runCatching { store.addClient(" HOME ") }.isFailure)
            val domestic = Project.Domestic.copy(client = home, active = false)
            assertTrue(runCatching { store.saveProject(null, Project.Domestic) }.isFailure)
            store.saveProject(null, domestic)
            assertTrue(runCatching { store.removeClient(home) }.isFailure)
            val renamed = home.copy(name = "Household")
            store.saveClient(home, renamed)
            assertTrue(runCatching { store.saveClient(home, home.copy(name = "Old")) }.isFailure)
            val current = store.observe(date).first().projects.single()
            assertEquals(renamed, current.client)
            val unused = store.addClient("HAL")
            assertTrue(runCatching { store.saveProject(current, current.copy(client = unused)) }.isFailure)
            assertTrue(runCatching { store.removeClient(renamed) }.isFailure)
            store.removeClient(unused)
            assertTrue(runCatching { store.addClient("HAL") }.isFailure)
            assertTrue(runCatching { store.saveProject(null, Project.Admin.copy(client = unused)) }.isFailure)
            assertEquals("Household", store.observe(date).first().clients.single().name)
        }
    }

    @Test fun atomicDescriptionChangeIdempotencyAndCompetingUpdates() = runBlocking {
        val dsp = Client(name = "DSP")
        val new = Project.Gamma.copy(client = dsp, id = UUID.randomUUID(), name = "BOREALIS", code = "BOREALIS", description = "North, Sky")
        open { store, db ->
            db.seedLegacy()
            store.saveClient(null, dsp)
            store.saveProject(null, new)
            store.saveProject(null, new)
            assertEquals(Project.entries + new, store.observe(date).first().projects)
            db.openHelper.writableDatabase.execSQL("""
                CREATE TRIGGER reject_description AFTER UPDATE ON projects
                WHEN NEW.description = 'Reject' BEGIN SELECT RAISE(ABORT, 'rejected'); END
            """.trimIndent())
            val bad = new.copy(name = "Other", description = "Reject")
            assertTrue(runCatching { store.saveProject(new, bad) }.isFailure)
            assertEquals(new, store.observe(date).first().projects.last())
            val results = listOf("One", "Two").map {
                async { runCatching { store.saveProject(new, new.copy(name = it)) } }
            }.awaitAll()
            assertEquals(1, results.count { it.isSuccess })
            assertTrue(results.single { it.isFailure }.exceptionOrNull() is ProjectConflict)
            val saved = store.observe(date).first().projects.last()
            assertEquals(new.description, saved.description)
            assertTrue(runCatching { store.saveProject(saved, saved.copy(name = " beta ")) }.isFailure)
        }
    }

    @Test fun staleDropsInactiveEditsAndUndo() = runBlocking {
        open { store, db ->
            db.seedLegacy()
            val original = store.observe(date).first()
            val entry = Allocation(Project.Alpha, 540, 600)
            store.save(original, listOf(entry))
            val stale = store.observe(date).first()
            val retired = Project.Alpha.copy(client = store.addClient("DSP"), active = false, name = "ATLAS")
            store.saveProject(Project.Alpha, retired)
            val drop = Allocation(Project.Alpha, 600, 615)
            assertTrue(runCatching { store.save(stale, stale.entries + drop) }.isFailure)
            val now = store.observe(date).first()
            assertEquals(listOf(entry.copy(project = retired)), now.entries)
            assertTrue(runCatching { store.save(now, now.entries + drop.copy(project = retired)) }.isFailure)
            val corrected = now.entries.single().copy(end = 615, description = "Review")
            store.save(now, listOf(corrected))
            val previous = store.observe(date).first()
            store.save(previous, listOf(corrected.copy(project = Project.Beta)))
            val current = store.observe(date).first()
            assertTrue(runCatching { store.save(current, previous.entries) }.isFailure)
            store.restore(current, previous.entries)
            assertEquals(previous, store.observe(date).first())
        }
    }
}
