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
                else db.execSQL("INSERT INTO projects VALUES (?, ?, ?, ?, 1, ?)", fields + project.name.nameKey())
            }
            entries.forEachIndexed { index, entry ->
                db.execSQL("INSERT INTO allocations VALUES (?, ?, ?, ?, ?, ?)", arrayOf<Any>(
                    entry.id.toString(), entry.project.id.toString(), date.plusDays(index.toLong()).toString(),
                    entry.start, entry.end, entry.description))
            }
            if (version == 2) {
                db.execSQL("INSERT INTO project_aliases VALUES (?, 'north', 'North', 0)",
                    arrayOf(Project.Alpha.id.toString()))
            }
            db.version = version
        }
    }

    @Test fun migrateClientsAndKeepAliasesAndEarlierEntries() = runBlocking {
        val a = Project.Alpha.copy(aliases = listOf("North"))
        val entry = Allocation(a, 540, 645, "Meeting")
        seed(listOf(entry), version = 2)
        val assigned = a.copy(client = "North Star")
        open { store, _ ->
            val day = store.observe(date).first()
            assertEquals(listOf(entry), day.entries)
            assertTrue(day.projects.all { it.client == null })
            store.saveProject(a, assigned)
            store.saveProject(Project.Beta, Project.Beta.copy(client = " north   STAR "))
            assertTrue(runCatching { store.saveProject(a, a.copy(client = "Other")) }.isFailure)
        }
        open { store, _ ->
            val day = store.observe(date).first()
            assertEquals(listOf(entry.copy(project = assigned)), day.entries)
            assertEquals("North Star", day.projects[1].client)
            store.saveProject(assigned, assigned.copy(client = "   "))
            assertEquals(listOf(entry), store.observe(date).first().entries)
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
        val atlas = Project.Alpha.copy(name = "Atlas", active = false, aliases = listOf("North"))
        open { store, _ ->
            entries.forEachIndexed { index, entry ->
                val day = store.observe(date.plusDays(index.toLong())).first()
                assertEquals(Project.entries, day.projects)
                assertEquals(listOf(entry), day.entries)
            }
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
        val new = Project.Gamma.copy(id = UUID.randomUUID(), name = "Borealis", aliases = listOf("North", "Sky"))
        open { store, db ->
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
        open { store, _ ->
            val original = store.observe(date).first()
            val entry = Allocation(Project.Alpha, 540, 600)
            store.save(original, listOf(entry))
            val stale = store.observe(date).first()
            val retired = Project.Alpha.copy(active = false, name = "Atlas")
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
