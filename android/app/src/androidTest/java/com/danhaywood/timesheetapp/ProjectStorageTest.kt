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

    @Test fun upgradeTenPreservesLinksAndQueue() = runBlocking {
        val entry = Allocation(Project.Alpha, 540, 600, "Review")
        seed(listOf(entry), 10)
        val client = UUID.randomUUID().toString()
        val ticket = UUID.randomUUID().toString()
        val link = UUID.randomUUID()
        val payload = """{"entry/${entry.id}":{"date":"$date","projectId":"${Project.Alpha.id}","start":540,"end":600,"description":"Review","links":[{"id":"$link","ticketId":"$ticket"}]}}"""
        context.openOrCreateDatabase(name, 0, null).use { db ->
            db.execSQL("INSERT INTO clients VALUES (?, 'DSP', 'dsp', 1, 'WI#')", arrayOf(client))
            db.execSQL("UPDATE projects SET clientId=?, description='Edited' WHERE id=?",
                arrayOf(client, Project.Alpha.id.toString()))
            db.execSQL("INSERT INTO tickets VALUES (?, ?, '001', '001', '', '')", arrayOf(ticket, client))
            db.execSQL("INSERT INTO activity_tickets VALUES (?, ?, ?)", arrayOf(link.toString(), entry.id.toString(), ticket))
            for (state in Delivery.entries) {
                db.execSQL("INSERT INTO pending_edits(operation,delivery,original,replacement,reapply) VALUES (?,?,'{}',?,?)",
                    arrayOf(state.name, state.name, payload, if (state == Delivery.Waiting) null else "guard"))
            }
        }
        repeat(2) {
            open { store, db ->
                val day = store.observe(date).first()
                val actual = day.entries.single()
                assertEquals(entry.copy(project = actual.project, links = setOf(TicketLink(UUID.fromString(ticket), link))), actual)
                assertEquals("Edited", actual.project.description)
                assertNull(actual.project.client!!.ticketPolicy)
                assertTrue(db.identities().owners().isEmpty())
                db.openHelper.readableDatabase.query("SELECT * FROM pending_edits ORDER BY sequence").use { rows ->
                    assertEquals(3, rows.count)
                    for (state in Delivery.entries) {
                        assertTrue(rows.moveToNext())
                        for ((field, value) in mapOf("operation" to state.name, "delivery" to state.name,
                            "original" to "{}", "replacement" to payload, "reapply" to if (state == Delivery.Waiting) null else "guard"))
                            assertEquals(value, rows.getString(rows.getColumnIndexOrThrow(field)))
                    }
                }
            }
        }
        open { store, db ->
            // An unrelated mapped day must not alter legacy signatures on this date.
            db.identities().insert(WeekOwner(client, 1, "Dan", true, 900, false))
            db.identities().insert(listOf(ServerReference(client, "day/2026-12-21", UUID.randomUUID().toString(), 1)))
            val before = store.observe(date).first()
            db.openHelper.writableDatabase.execSQL("DELETE FROM pending_edits WHERE delivery != 'Waiting'")
            store.restore(before, emptyList())
            assertNull(db.pending().head())
        }
    }

    @Test fun upgradeNineSeedsOnceAndQueuesExplicitClear() = runBlocking {
        seed(emptyList(), 9)
        val id = UUID.randomUUID()
        context.openOrCreateDatabase(name, 0, null).use { db ->
            db.execSQL("INSERT INTO clients VALUES (?, 'DSP', 'dsp', 1)", arrayOf(id.toString()))
            db.execSQL("INSERT INTO tickets VALUES (?, ?, '001', '001', '', '')",
                arrayOf(UUID.randomUUID().toString(), id.toString()))
        }
        open { store, db ->
            val dsp = store.observe(date).first().clients.single()
            assertEquals("WI#", dsp.ticketPrefix)
            assertEquals(0, db.pending().count().first())
            store.saveClient(dsp, dsp.copy(ticketPrefix = null))
        }
        open { store, db ->
            val day = store.observe(date).first()
            assertNull(day.clients.single().ticketPrefix)
            assertEquals("001", day.book.tickets.values.single().number)
            val edit = db.pending().head()!!.edit()
            val key = "client/$id"
            assertEquals("WI#", JSONObject(edit.before.getValue(key)).getString("ticketPrefix"))
            assertEquals(JSONObject.NULL, JSONObject(edit.after.getValue(key)).get("ticketPrefix"))
        }
    }

    @Test fun upgradePreservesCancellationOfAnUnsentClientCreation() = runBlocking {
        seed(emptyList(), 9)
        val id = UUID.randomUUID()
        val legacy = """{"client/$id":{"name":"Acme","included":true}}"""
        context.openOrCreateDatabase(name, 0, null).use { db ->
            db.execSQL("INSERT INTO clients VALUES (?, 'Acme', 'acme', 1)", arrayOf(id.toString()))
            db.execSQL("INSERT INTO pending_edits VALUES (1, 'new', 'Waiting', '{}', ?, NULL)", arrayOf(legacy))
        }
        open { store, db ->
            store.removeClient(store.observe(date).first().clients.single())
            assertEquals(0, db.pending().count().first())
        }
    }

    @Test fun earlyNineUpgradeKeepsPendingOperations() = runBlocking {
        seed(emptyList(), 9)
        context.openOrCreateDatabase(name, 0, null).use { db ->
            db.execSQL("ALTER TABLE pending_edits DROP COLUMN reapply")
            db.execSQL("INSERT INTO pending_edits VALUES (1, 'op', 'Waiting', '{}', '{}')")
        }
        open { _, db -> assertEquals("op", db.pending().head()!!.operation) }
    }

    @Test fun upgradeVersionEightLeavesExistingWorkOutsideQueue() = runBlocking {
        val entry = Allocation(Project.Alpha, 540, 600, "Existing")
        seed(listOf(entry), 8)
        open { store, db ->
            val day = store.observe(date).first()
            assertEquals(entry.id, day.entries.single().id)
            assertEquals(0, db.pending().count().first())
            store.save(day, emptyList())
            assertEquals(1, db.pending().count().first())
        }
    }

    @Test fun upgradeVersionSevenAndPreserveHiddenAliases() = runBlocking {
        seed(listOf(Allocation(Project.Alpha, 540, 600, "Notes")), 7)
        open { store, _ ->
            val project = store.observe(date).first().projects.first()
            assertNull(project.description)
            store.saveProject(project, project.copy(name = "North", client = store.addClient("DSP"),
                description = "Mixed, Case", argb = 0xff123abc.toInt()))
        }
        open { store, _ ->
            val entry = store.observe(date).first().entries.single()
            assertEquals("Notes", entry.description)
            assertEquals("Mixed, Case", entry.project.description)
            assertEquals(0xff123abc.toInt(), entry.project.argb)
            assertEquals(listOf("North"), entry.project.aliases)
            store.saveProject(entry.project, entry.project.copy(description = " "))
            assertNull(store.observe(date).first().projects.first().description)
        }
    }

    @Test fun upgradeVersionSixNormalisesCodesWithoutMergingWork() = runBlocking {
        val entry = Allocation(Project.Alpha, 540, 600, "Keep mixed Case")
        seed(listOf(entry), version = 6)
        val client = Client(name = "Acme", included = false)
        val link = TicketLink(UUID.randomUUID())
        val other = UUID.randomUUID()
        context.openOrCreateDatabase(name, 0, null).use { db ->
            db.execSQL("INSERT INTO clients VALUES (?, 'Acme', 'acme', 0)", arrayOf(client.id.toString()))
            db.execSQL("UPDATE projects SET clientId = ?", arrayOf(client.id.toString()))
            listOf("BA-CM (maint)", "BA-CM (admin)", "Straße", "Strasse").forEachIndexed { i, code ->
                db.execSQL("UPDATE projects SET name = ?, nameKey = ? WHERE position = ?",
                    arrayOf<Any>(code, code.nameKey(), i))
            }
            for ((id, code) in listOf(link.ticketId to "ß#001", other to "ss#001")) {
                db.execSQL("INSERT INTO tickets VALUES (?, ?, ?, ?, 'Ticket title', 'Details')",
                    arrayOf(id.toString(), client.id.toString(), code, code.lowercase()))
            }
            db.execSQL("INSERT INTO activity_tickets VALUES (?, ?, ?)",
                arrayOf(link.id.toString(), entry.id.toString(), link.ticketId.toString()))
        }
        repeat(2) {
            open { store, db ->
                val day = store.observe(date).first()
                assertEquals(listOf("BA-CM (MNT)", "BA_CM (ADM)", "STRASSE", "STRASSE-2"),
                    day.projects.take(4).map { it.name })
                val project = Project.Alpha.copy(name = "BA-CM (MNT)", aliases = listOf("North"), client = client)
                assertEquals(entry.copy(project = project, links = setOf(link)), day.entries.single())
                assertEquals(Ticket(client.id, "SS#001", "Ticket title", "Details", link.ticketId),
                    day.book.tickets[link.ticketId])
                assertEquals("SS#001-2", day.book.tickets.getValue(other).number)
                assertTrue(db.tickets().all().all { it.numberKey == it.number.lowercase() })
                assertTrue(db.projects().projects().all { it.nameKey == it.name.nameKey() })
                assertEquals(60, MonthlyTotals(store.totals(java.time.YearMonth.from(date)).first()).recordedMinutes)
                assertTrue(runCatching { store.saveProject(null, project.copy(id = UUID.randomUUID(), name = "straße")) }.isFailure)
                assertTrue(runCatching { store.addClient("x".repeat(101)) }.isFailure)
                assertEquals(day, store.observe(date).first())
            }
        }
    }

    @Test fun upgradeVersionFivePreservesUnresolvedAndInactiveTime() = runBlocking {
        val entry = Allocation(Project.Beta, 540, 600, "PF-123")
        seed(listOf(entry), 5)
        val client = Client(name = "Home", included = false)
        context.openOrCreateDatabase(name, 0, null).use {
            it.execSQL("INSERT INTO clients VALUES (?, 'Home', 'home', 0)", arrayOf(client.id.toString()))
            it.execSQL("UPDATE projects SET active = 0, clientId = ? WHERE name = 'Beta'", arrayOf(client.id.toString()))
        }
        open { store, _ ->
            val snapshot = store.observe(date).first()
            assertEquals(listOf(entry.copy(project = Project.Beta.normalised().copy(client = client, active = false))), snapshot.entries)
            assertNull(snapshot.projects.first().client)
            assertEquals(TicketBook(), snapshot.book)
            assertEquals(60, MonthlyTotals(store.totals(java.time.YearMonth.from(date)).first()).recordedMinutes)
        }
    }

    @Test fun upgradeCatalogueOncePreservingWorkAndCustomisations() = runBlocking {
        val history = Allocation(Project.Beta, 540, 600, "Review")
        val home = Allocation(Project.Domestic, 720, 750)
        seed(listOf(history, home), 4)
        context.openOrCreateDatabase(name, 0, null).use {
            it.execSQL("UPDATE projects SET name = 'Custom', nameKey = 'custom' WHERE position = 2")
            it.execSQL("INSERT INTO clients VALUES (?, 'ecp', 'ecp', 0)", arrayOf(UUID.randomUUID().toString()))
        }
        var saved: DaySnapshot? = null
        open { store, _ ->
            val day = store.observe(date).first()
            assertEquals(4, day.clients.size)
            assertFalse(day.clients.single { it.name == "ecp" }.included)
            assertEquals(8, day.projects.count { it.client?.name == "ecp" })
            assertEquals(listOf(history.copy(project = Project.Beta.normalised().copy(active = false))), day.entries)
            assertEquals(listOf("North"), day.projects.single { it.id == Project.Alpha.id }.aliases)
            assertTrue(day.projects.any { it.name == "CUSTOM" && it.active })
            assertFalse(day.projects.any { it.name == "DELTA" || it.name == "ADMIN" })
            val domestic = day.projects.single { it.name == "DOMESTIC" }
            assertEquals(Project.Domestic.id, domestic.id)
            assertEquals("Home", domestic.client?.name)
            assertEquals(listOf(home.copy(project = domestic)), store.observe(date.plusDays(1)).first().entries)
            val tda = day.projects.single { it.name == "TDA1" }
            store.saveProject(tda, tda.copy(name = "Renamed"))
            saved = store.observe(date).first()
        }
        open { store, _ -> assertEquals(saved, store.observe(date).first()) }
    }

    @Test fun upgradeMixedLabelsAfterInterruptedMigration() = runBlocking {
        val entry = Allocation(Project.Alpha, 540, 600, "Review")
        seed(listOf(entry), 3)
        context.openOrCreateDatabase(name, 0, null).use {
            it.execSQL("UPDATE projects SET client = ' North Star ' WHERE position = 0")
            it.execSQL("UPDATE projects SET active = 0, client = ' north  STAR ' WHERE position = 1")
            it.execSQL("UPDATE projects SET name='Chores', nameKey='chores', client = ' ' WHERE position = 2")
            it.execSQL("UPDATE projects SET name='Unassigned', nameKey='unassigned' WHERE position = 3")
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
            val client = day.clients.single { it.name == "North Star" }
            assertEquals("North Star", client.name)
            assertTrue(client.included)
            assertEquals(Project.entries.take(2).map { it.id }, day.projects.take(2).map { it.id })
            assertEquals(listOf(client, client), day.projects.take(2).map { it.client })
            assertFalse(day.projects[1].active)
            assertEquals(listOf("CHORES", "UNASSIGNED"), day.projects.filter { it.client == null }.map { it.name })
            assertEquals(listOf(entry.copy(project = Project.Alpha.normalised().copy(
                aliases = listOf("North"), client = client))), day.entries)
            saved = day
        }
        open { store, _ -> assertEquals(saved, store.observe(date).first()) }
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
            assertTrue(runCatching { store.saveProject(null, Project.Admin.copy(client = unused)) }.isFailure)
            assertEquals("Household", store.observe(date).first().clients.single().name)
        }
    }

    @Test fun migrateClientsAndKeepAliasesAndEarlierEntries() = runBlocking {
        val a = Project.Alpha.normalised().copy(aliases = listOf("North"))
        val entry = Allocation(a, 540, 645, "Meeting")
        seed(listOf(entry, Allocation(Project.Beta, 600, 615)), version = 2)
        val beta = Project.Beta.normalised().copy(active = false)
        val client = Client(name = "North Star")
        val assigned = a.copy(client = client)
        open { store, _ ->
            val day = store.observe(date).first()
            assertEquals(listOf(entry), day.entries)
            assertTrue(day.projects.take(2).all { it.client == null })
            store.saveClient(null, client)
            store.saveProject(a, assigned)
            store.saveProject(beta, beta.copy(client = client))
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
        val alpha = Project.Alpha.normalised().copy(active = false)
        val beta = Project.Beta.normalised().copy(active = false)
        lateinit var atlas: Project
        open { store, _ ->
            entries.forEachIndexed { index, entry ->
                val day = store.observe(date.plusDays(index.toLong())).first()
                assertEquals(listOf(alpha, beta), day.projects.take(2))
                assertEquals(listOf(entry.copy(project = entry.project.normalised().copy(active = false))), day.entries)
            }
            val dsp = store.observe(date).first().clients.single { it.name == "DSP" }
            atlas = alpha.copy(client = dsp, name = "ATLAS", description = "North")
            store.saveProject(alpha, atlas)
        }
        open { store, _ ->
            val day = store.observe(date).first()
            assertEquals(listOf(atlas, beta), day.projects.take(2))
            assertEquals(listOf(entries.first().copy(project = atlas)), day.entries)
            assertEquals(listOf(entries.last().copy(project = beta)), store.observe(date.plusDays(1)).first().entries)
        }
    }

    @Test fun atomicDescriptionChangeIdempotencyAndCompetingUpdates() = runBlocking {
        val dsp = Client(name = "DSP")
        val new = Project.Gamma.copy(client = dsp, id = UUID.randomUUID(), name = "BOREALIS", description = "North, Sky")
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
