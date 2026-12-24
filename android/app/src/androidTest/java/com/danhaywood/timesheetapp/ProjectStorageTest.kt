package com.danhaywood.timesheetapp

import android.content.Context
import androidx.test.platform.app.InstrumentationRegistry
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import org.json.JSONObject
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
        val db = starterDatabase(context, name)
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
            store.saveProject(project, project.copy(description = "Edited"))
        }
        open { store, _ ->
            val day = store.observe(date).first()
            assertEquals("TDA1", day.entries.single().project.code)
            assertEquals("Edited", day.entries.single().project.description)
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
            val bad = new.copy(description = "Reject")
            assertTrue(runCatching { store.saveProject(new, bad) }.isFailure)
            assertEquals(new, store.observe(date).first().projects.last())
            val results = listOf("One", "Two").map {
                async { runCatching { store.saveProject(new, new.copy(description = it)) } }
            }.awaitAll()
            assertEquals(1, results.count { it.isSuccess })
            assertTrue(results.single { it.isFailure }.exceptionOrNull() is ProjectConflict)
            val saved = store.observe(date).first().projects.last()
            assertTrue(saved.description in listOf("One", "Two"))
            assertTrue(runCatching { store.saveProject(saved, saved.copy(code = " beta ")) }.isFailure)
        }
    }

    @Test fun staleDropsInactiveEditsAndUndo() = runBlocking {
        open { store, db ->
            db.seedLegacy()
            val original = store.observe(date).first()
            val entry = Allocation(Project.Alpha, 540, 600)
            store.save(original, listOf(entry))
            val stale = store.observe(date).first()
            val retired = Project.Alpha.copy(client = store.addClient("DSP"), active = false, description = "ATLAS")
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

    @Test fun version12KeepsLegacyNameWithoutReservingItsCode() = upgrade(12)
    @Test fun version13PreservesWorkingStore() = upgrade(13)
    @Test fun version14PreservesWorkingStore() = upgrade(14)

    private fun upgrade(version: Int) = runBlocking {
        val tables = runner.context.assets.open("${TimesheetDatabase::class.java.name}/$version.json")
            .bufferedReader().use { JSONObject(it.readText()).getJSONObject("database").getJSONArray("entities") }
        val client = UUID.randomUUID().toString()
        val project = UUID.randomUUID().toString()
        val ticket = UUID.randomUUID()
        val payload = """{"project/ONE":{"name":"TWO"}}"""
        context.openOrCreateDatabase(name, Context.MODE_PRIVATE, null).use { db ->
            for (i in 0 until tables.length()) {
                val table = tables.getJSONObject(i)
                fun create(item: JSONObject) {
                    db.execSQL(item.getString("createSql").replace("\${TABLE_NAME}", table.getString("tableName")))
                }
                create(table)
                val indices = table.optJSONArray("indices") ?: continue
                for (j in 0 until indices.length()) create(indices.getJSONObject(j))
            }
            db.execSQL("INSERT INTO clients VALUES (?, 'DSP', 'dsp', 1, 'WI#', 'ITEMISED', 'DSP')", arrayOf(client))
            db.execSQL("INSERT INTO projects VALUES (?, 'TWO', -1, 0, 0, 'two', ?, NULL, 'ONE')", arrayOf(project, client))
            db.execSQL("INSERT INTO project_aliases VALUES (?, 'old', 'Old', 0)", arrayOf(project))
            db.execSQL("INSERT INTO tickets VALUES (?, ?, '001', '001', '', '', 0, 0)", arrayOf(ticket.toString(), client))
            db.execSQL("INSERT INTO allocations (id,projectId,date,start,end,description,unscheduledSeconds,nullNotes,ticketNumbers) VALUES (?, ?, ?, 540, 600, 'Work', NULL, 0, '001')",
                arrayOf(UUID.randomUUID().toString(), project, date.toString()))
            db.execSQL("INSERT INTO week_owners (id,revision,name,active,incrementSeconds,wholeMinutes) VALUES ('dan', 1, 'Dan', 1, 900, 0)")
            db.execSQL("INSERT INTO server_references VALUES ('dan', 'project/ONE', 'ONE', 17)")
            db.execSQL("INSERT INTO pending_edits VALUES (1,'op','Sent','{}',?,NULL)", arrayOf(payload))
            db.version = version
        }
        open { store, db ->
            assertEquals(SetupState.Legacy, db.installation().read().state)
            assertTrue(db.installation().baseline().isEmpty())
            assertTrue(runCatching { db.install(setupCatalogue()) }.isFailure)
            val before = store.observe(date).first()
            val original = before.projects.single()
            store.saveProject(original, original.copy(description = "Changed"))
            val second = Project(UUID.randomUUID(), "", -1, client = before.clients.single(), code = " two ")
            store.saveProject(null, second)
            assertTrue(runCatching { store.saveProject(null, second.copy(id = UUID.randomUUID(), code = "one")) }.isFailure)
        }
        open { store, db ->
            val after = store.observe(date).first()
            assertEquals(listOf("ONE", "TWO"), after.projects.map { it.code })
            assertEquals(listOf("TWO", "TWO"), after.projects.map { it.name })
            assertEquals(listOf("Old"), after.projects.first().aliases)
            assertEquals(setOf(TicketLink(ticket)), after.entries.single().links)
            assertEquals(ActivityOrigin.ANDROID, after.entries.single().origin)
            assertTrue(db.identities().owners().single().recordsTimes)
            assertEquals(17L, after.context.references.getValue("project/ONE").revision)
            assertEquals(payload, db.pending().head()!!.replacement)
            val total = store.totals(java.time.YearMonth.from(date)).first().single()
            assertEquals("ONE", total.name)
            assertEquals(60, total.minutes)
        }
    }
}
