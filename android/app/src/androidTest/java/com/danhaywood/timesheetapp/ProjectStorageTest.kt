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
        val db = TimesheetDatabase.open(context, name)
        try {
            block(RoomDayStore(db), db)
        } finally {
            db.close()
        }
    }

    private fun seed(entries: List<Allocation>, version: Int = 1) {
        val asset = "${TimesheetDatabase::class.java.name}/$version.json"
        val schema = runner.context.assets.open(asset).bufferedReader().use {
            JSONObject(it.readText()).getJSONObject("database")
        }
        context.openOrCreateDatabase(name, Context.MODE_PRIVATE, null).use { db ->
            val tables = schema.getJSONArray("entities")
            for (i in 0 until tables.length()) {
                val table = tables.getJSONObject(i)
                fun create(item: JSONObject) {
                    db.execSQL(item.getString("createSql").replace("\${TABLE_NAME}", table.getString("tableName")))
                }
                create(table)
                val indices = table.optJSONArray("indices") ?: continue
                for (j in 0 until indices.length()) create(indices.getJSONObject(j))
            }
            Project.entries.forEachIndexed { index, project ->
                val fields = arrayOf<Any>(project.id.toString(), project.name, project.argb, index)
                if (version == 1) db.execSQL("INSERT INTO projects VALUES (?, ?, ?, ?)", fields)
                else db.execSQL("INSERT INTO projects(id,name,argb,position,active,nameKey) VALUES (?, ?, ?, ?, 1, ?)", fields + project.name.nameKey())
            }
            entries.forEachIndexed { index, entry ->
                db.execSQL("INSERT INTO allocations VALUES (?, ?, ?, ?, ?, ?)", arrayOf<Any>(
                    entry.id.toString(), entry.project.id.toString(), date.plusDays(index.toLong()).toString(),
                    entry.start, entry.end, entry.description))
            }
            if (version >= 2) {
                db.execSQL("INSERT INTO project_aliases VALUES (?, 'north', 'North', 0)",
                    arrayOf(Project.Alpha.id.toString()))
            }
            db.version = version
        }
    }

    @Test fun upgradeMixedLabelsAfterInterruptedMigration() = runBlocking {
        val entry = Allocation(Project.Alpha, 540, 600, "Review")
        seed(listOf(entry), 3)
        context.openOrCreateDatabase(name, 0, null).use {
            it.execSQL("UPDATE projects SET client = ' North Star ' WHERE position = 0")
            it.execSQL("UPDATE projects SET active = 0, client = ' north  STAR ' WHERE position = 1")
            it.execSQL("UPDATE projects SET client = ' ' WHERE position = 2")
            it.execSQL("CREATE TRIGGER stop BEFORE UPDATE ON projects BEGIN SELECT RAISE(ABORT,'blocked'); END")
        }
        assertTrue(runCatching { open { store, _ -> store.observe(date).first() } }.isFailure)
        context.openOrCreateDatabase(name, 0, null).use {
            assertEquals(3, it.version)
            it.execSQL("DROP TRIGGER stop")
        }
        var saved: DaySnapshot? = null
        open { store, _ ->
            val day = store.observe(date).first()
            val client = day.clients.single()
            assertEquals("North Star", client.name)
            assertTrue(client.included)
            assertEquals(Project.entries.map { it.id }, day.projects.map { it.id })
            assertEquals(listOf(client, client), day.projects.take(2).map { it.client })
            assertFalse(day.projects[1].active)
            assertTrue(day.projects.drop(2).all { it.client == null })
            assertEquals(listOf(entry.copy(project = Project.Alpha.copy(
                aliases = listOf("North"), client = client))), day.entries)
            saved = day
        }
        open { store, _ -> assertEquals(saved, store.observe(date).first()) }
    }

    @Test fun protectDirectoryDuringRetriesAndConcurrentWrites() = runBlocking {
        open { store, _ ->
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
            store.saveProject(current, current.copy(client = store.addClient("HAL")))
            store.removeClient(renamed)
            assertTrue(runCatching { store.saveProject(null, Project.Admin.copy(client = renamed)) }.isFailure)
            assertEquals("HAL", store.observe(date).first().clients.single().name)
        }
    }

    @Test fun migrateClientsAndKeepAliasesAndEarlierEntries() = runBlocking {
        val a = Project.Alpha.copy(aliases = listOf("North"))
        val entry = Allocation(a, 540, 645, "Meeting")
        seed(listOf(entry), version = 2)
        val client = Client(name = "North Star")
        val assigned = a.copy(client = client)
        open { store, _ ->
            val day = store.observe(date).first()
            assertEquals(listOf(entry), day.entries)
            assertTrue(day.projects.all { it.client == null })
            store.saveClient(null, client)
            store.saveProject(a, assigned)
            store.saveProject(Project.Beta, Project.Beta.copy(client = client))
            assertTrue(runCatching { store.saveProject(a, a.copy(client = store.addClient("Other"))) }.isFailure)
        }
        open { store, _ ->
            val day = store.observe(date).first()
            assertEquals(listOf(entry.copy(project = assigned)), day.entries)
            assertEquals("North Star", day.projects[1].client?.name)
            assertTrue(runCatching { store.saveProject(assigned, assigned.copy(client = null)) }.isFailure)
            assertEquals(day, store.observe(date).first())
        }
    }

    @Test fun migrateTwoDaysAfterFailureThenReopen() = runBlocking {
        val entries = listOf(Allocation(Project.Alpha, 540, 600, "Review"), Allocation(Project.Beta, 1425, 1440))
        seed(entries)
        // Fail after ALTER TABLE to prove the schema changes roll back too.
        context.openOrCreateDatabase(name, 0, null).use { db ->
            db.execSQL("CREATE TRIGGER fail_update BEFORE UPDATE ON projects BEGIN SELECT RAISE(ABORT,'blocked'); END")
        }
        assertTrue(runCatching { open { store, _ -> store.observe(date).first() } }.isFailure)
        context.openOrCreateDatabase(name, 0, null).use { db ->
            assertEquals(1, db.version)
            db.execSQL("DROP TRIGGER fail_update")
        }
        val dsp = Client(name = "DSP")
        val atlas = Project.Alpha.copy(client = dsp, name = "Atlas", active = false, aliases = listOf("North"))
        open { store, _ ->
            entries.forEachIndexed { index, entry ->
                val day = store.observe(date.plusDays(index.toLong())).first()
                assertEquals(Project.entries, day.projects)
                assertEquals(listOf(entry), day.entries)
            }
            store.saveClient(null, dsp)
            store.saveProject(Project.Alpha, atlas)
        }
        open { store, _ ->
            val day = store.observe(date).first()
            assertEquals(listOf(atlas) + Project.entries.drop(1), day.projects)
            assertEquals(listOf(entries.first().copy(project = atlas)), day.entries)
            assertEquals(listOf(entries.last()), store.observe(date.plusDays(1)).first().entries)
        }
    }

    @Test fun atomicAliasChangeIdempotencyAndCompetingUpdates() = runBlocking {
        val dsp = Client(name = "DSP")
        val new = Project.Gamma.copy(client = dsp, id = UUID.randomUUID(), name = "Borealis", aliases = listOf("North", "Sky"))
        open { store, db ->
            db.seedLegacy()
            store.saveClient(null, dsp)
            store.saveProject(null, new)
            store.saveProject(null, new)
            assertEquals(Project.entries + new, store.observe(date).first().projects)
            db.openHelper.writableDatabase.execSQL("""
                CREATE TRIGGER reject_alias BEFORE INSERT ON project_aliases
                WHEN NEW.alias = 'Reject' BEGIN SELECT RAISE(ABORT, 'rejected'); END
            """.trimIndent())
            val bad = new.copy(name = "Other", aliases = listOf("OK", "Reject"))
            assertTrue(runCatching { store.saveProject(new, bad) }.isFailure)
            assertEquals(new, store.observe(date).first().projects.last())
            val results = listOf("One", "Two").map {
                async { runCatching { store.saveProject(new, new.copy(name = it)) } }
            }.awaitAll()
            assertEquals(1, results.count { it.isSuccess })
            assertTrue(results.single { it.isFailure }.exceptionOrNull() is ProjectConflict)
            val saved = store.observe(date).first().projects.last()
            assertEquals(new.aliases, saved.aliases)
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
            val retired = Project.Alpha.copy(client = store.addClient("DSP"), active = false, name = "Atlas")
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
