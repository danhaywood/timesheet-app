package com.danhaywood.timesheetapp

import androidx.test.platform.app.InstrumentationRegistry
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

internal fun revisedCatalogue(revision: Int = 2, active: Boolean = false): String {
    val root = JSONObject(mobileFixture())
    val week = root.getJSONObject("data").getJSONObject("simple")
        .getJSONObject("timesheet_WeeklyEditor").getJSONObject("typedWeek")
    val projects = week.getJSONArray("projects")
    val first = projects.getJSONObject(0)
    projects.put(JSONObject(first.toString()).put("projectCode", "NEW").put("name", "NEW")
        .put("palettePosition", 82).put("clientCode", "EXTRA"))
    first.put("revision", revision).put("active", active).put("description", "Web")
    val clients = week.getJSONArray("clients")
    clients.put(JSONObject(clients.getJSONObject(2).toString()).put("clientCode", "EXTRA").put("name", "Extra"))
    val tickets = week.getJSONArray("tickets")
    tickets.put(JSONObject(tickets.getJSONObject(0).toString()).put("ticketNumber", "NEW-1").put("clientCode", "EXTRA"))
    return root.toString()
}

class CatalogueStorageTest {
    private fun exercise(test: suspend (TimesheetDatabase) -> Unit) = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val name = "refresh-${UUID.randomUUID()}"
        val db = TimesheetDatabase.open(context, name)
        try {
            db.install(setupCatalogue())
            test(db)
        } finally {
            db.close()
            context.deleteDatabase(name)
        }
    }

    @Test fun retireRestoreAndRepeat() = exercise { db ->
        val store = RoomDayStore(db)
        suspend fun day() = store.observe(setupMonday).first()
        val before = day()
        val project = before.projects.single { it.code == "TDA1" }
        val ticket = before.book.tickets.values.single { it.number == "001" }
        val entry = Allocation(project, 540, 600, links = setOf(TicketLink(ticket.id)))
        store.save(before, listOf(entry))
        val queue = db.pending().all()
        val plan = db.refreshCatalogue(setupCatalogue(revisedCatalogue()))
        assertEquals(setOf("client/EXTRA", "project/NEW", "ticket/NEW-1"), plan.additions)
        assertEquals(setOf("project/TDA1"), plan.updates)
        assertFalse(day().entries.single().project.active)
        val extra = day().projects.single { it.code == "NEW" }.client!!
        assertFalse(extra.included)
        assertEquals(extra.id, day().book.tickets.values.single { it.number == "NEW-1" }.clientId)
        db.refreshCatalogue(setupCatalogue(revisedCatalogue(3, true)))
        assertEquals(entry.copy(project = project.copy(description = "Web")), day().entries.single())
        val sql = db.openHelper.writableDatabase
        fun changes() = sql.query("SELECT total_changes()").use { it.moveToFirst(); it.getLong(0) }
        val count = changes()
        assertEquals(CataloguePlan(emptySet(), emptySet(), emptySet(), emptyMap()),
            db.refreshCatalogue(setupCatalogue(revisedCatalogue(3, true))))
        assertEquals(count, changes())
        assertEquals(queue, db.pending().all())
        assertTrue(db.timesheet().entries("2026-12-20").isEmpty())
    }

    @Test fun protectMixedAndEarlierEdits() = exercise { db ->
        val downloaded = setupCatalogue(revisedCatalogue())
        val store = RoomDayStore(db)
        suspend fun day() = store.observe(setupMonday).first()
        val project = day().projects.single { it.code == "TDA1" }
        val edited = project.copy(description = "Local")
        store.saveProject(project, edited)
        val ticket = Ticket(project.client!!.id, "NEW-1")
        val entry = Allocation(edited, 540, 600, links = setOf(TicketLink(ticket.id)))
        store.saveWithTickets(day(), listOf(entry), listOf(ticket))
        val queue = db.pending().all()
        val baseline = db.installation().baseline().single { it.record == "project/TDA1" }
        repeat(2) {
            val plan = db.refreshCatalogue(downloaded)
            assertEquals(setOf("project/TDA1", "ticket/NEW-1"), plan.deferred.keys)
            assertEquals(queue, db.pending().all())
            assertTrue(baseline in db.installation().baseline())
            assertEquals(entry, day().entries.single())
            assertTrue(day().projects.any { it.code == "NEW" })
        }
    }

    @Test fun deferClientNameCollisionAndItsNewDependants() = exercise { db ->
        val client = db.projects().clients().first { it.code == "UNUSED" }.client()
        RoomDayStore(db).saveClient(client, client.copy(name = "Extra"))
        val plan = db.refreshCatalogue(setupCatalogue(revisedCatalogue()))
        assertEquals(setOf("client/EXTRA", "project/NEW", "ticket/NEW-1"), plan.deferred.keys)
        assertEquals(setOf("project/TDA1"), plan.updates)
        assertEquals("UNUSED", db.projects().clients().single { it.name == "Extra" }.code)
    }

    @Test fun swapCleanNamesWithoutReplacingClients() = exercise { db ->
        val before = db.projects().clients().associateBy { it.code }
        val root = JSONObject(mobileFixture())
        val clients = root.getJSONObject("data").getJSONObject("simple")
            .getJSONObject("timesheet_WeeklyEditor").getJSONObject("typedWeek").getJSONArray("clients")
        clients.getJSONObject(0).put("name", "ECP").put("revision", 2)
        clients.getJSONObject(1).put("name", "DSP").put("revision", 2)
        val plan = db.refreshCatalogue(setupCatalogue(root.toString()))
        assertEquals(setOf("client/DSP", "client/ECP"), plan.updates)
        val after = db.projects().clients().associateBy { it.code }
        assertEquals(before.mapValues { it.value.id }, after.mapValues { it.value.id })
        assertEquals("ECP", after.getValue("DSP").name)
    }

    @Test fun rollbackThenRetry() = exercise { db ->
        val sql = db.openHelper.writableDatabase
        val before = db.installation().baseline()
        val next = setupCatalogue(revisedCatalogue())
        sql.execSQL("""CREATE TRIGGER fail_refresh BEFORE UPDATE ON catalogue_baseline
            BEGIN SELECT RAISE(ABORT, 'test failure'); END""")
        assertTrue(runCatching { db.refreshCatalogue(next) }.isFailure)
        sql.execSQL("DROP TRIGGER fail_refresh")
        assertEquals(before, db.installation().baseline())
        assertEquals(5, db.projects().projects().size)
        assertEquals(3, db.refreshCatalogue(next).additions.size)
        assertTrue(db.pending().all().isEmpty())
    }
}
