package com.danhaywood.timesheetapp

import androidx.test.platform.app.InstrumentationRegistry
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

internal fun catalogueFixture(weekText: String = mobileFixture(), change: (JSONObject) -> Unit = {}): ByteArray {
    val root = JSONObject(weekText)
    val editor = root.getJSONObject("data").getJSONObject("simple").getJSONObject("timesheet_WeeklyEditor")
    val week = editor.remove("typedWeek") as JSONObject
    val catalogue = JSONObject().put("ownerId", week.getJSONObject("owner").getString("id"))
        .put("datasetId", "00000000-0000-0000-0000-000000000385")
        .put("restoreId", "00000000-0000-0000-0000-000000000386")
        .put("complete", true).put("scope", "ALL_CATALOGUE").put("writable", false).put("deletions", JSONArray())
    for ((kind, key) in mapOf("clients" to "clientCode", "projects" to "projectCode", "tickets" to "ticketNumber")) {
        val rows = week.getJSONArray(kind)
        for (i in 0 until rows.length()) {
            val row = rows.getJSONObject(i)
            val id = UUID.nameUUIDFromBytes((kind + row.getString(key)).toByteArray())
            row.put("generation", id.toString())
        }
        catalogue.put(kind, rows)
    }
    change(catalogue)
    editor.put("myCatalogue", catalogue)
    return root.toString().toByteArray()
}

internal suspend fun downloadFixture(bytes: ByteArray = catalogueFixture()) =
    downloadCatalogue(setupOrigin, setupCatalogue().owner) { MobileReply(200, bytes) }

class AssociationStorageTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    private suspend fun exercise(test: suspend (TimesheetDatabase) -> Unit) {
        val name = "association-${UUID.randomUUID()}"
        val db = TimesheetDatabase.open(context, name)
        try { test(db) } finally { db.close(); context.deleteDatabase(name) }
    }

    @Test fun upgradeAllStates() = runBlocking {
        for (state in SetupState.entries) {
            val name = "upgrade-${UUID.randomUUID()}"
            val old = TimesheetDatabase.open(context, name)
            if (state == SetupState.Installed) {
                old.install(setupCatalogue())
                val store = RoomDayStore(old)
                val before = store.observe(setupMonday).first()
                val project = before.projects.first { it.code == "TDA1" }
                val ticket = Ticket(project.client!!.id, "NEW-2")
                store.saveWithTickets(before, listOf(Allocation(project, 540, 600,
                    links = setOf(TicketLink(ticket.id)))), listOf(ticket))
                store.saveProject(project, project.copy(description = "Keep me"))
            } else old.installation().update(Installation(state = state))
            val baseline = old.installation().baseline()
            val pending = old.pending().all()
            val day = RoomDayStore(old).observe(setupMonday).first()
            old.close()
            // Version 16 is additive. Recreate the 15 layout with real populated rows.
            context.openOrCreateDatabase(name, 0, null).use { db ->
                for (table in listOf("sync_state","activity_feed","activity_day","activity_base","activity_attempt","catalogue_attempt", "catalogue_resolution", "catalogue_correction",
                    "catalogue_identity", "catalogue_evidence", "catalogue_deletions"))
                    db.execSQL("DROP TABLE $table")
                db.version = 15
            }
            val upgraded = TimesheetDatabase.open(context, name)
            try {
                assertEquals(state, upgraded.installation().read().state)
                assertNull(upgraded.association().read())
                assertEquals(day, RoomDayStore(upgraded).observe(setupMonday).first())
                assertEquals(pending, upgraded.pending().all())
                assertEquals(baseline, upgraded.installation().baseline())
            } finally { upgraded.close(); context.deleteDatabase(name) }
        }
    }

    @Test fun confirmationRollsBackAndChecksLocalInputs() = runBlocking {
        exercise { db ->
            db.install(setupCatalogue())
            val download = downloadFixture()
            suspend fun review() = (db.receive(download) as CatalogueResult.Review).review
            val stale = review()
            assertTrue(stale.plan.exceptions.isEmpty())
            val project = RoomDayStore(db).observe(setupMonday).first().projects.first()
            RoomDayStore(db).saveProject(project, project.copy(description = "Local"))
            assertTrue(runCatching { db.confirmAssociation(stale) }.isFailure)
            val current = review()
            val queued = db.pending().all()
            assertTrue("project/" + project.code in current.plan.exceptions)
            val sql = db.openHelper.writableDatabase
            sql.execSQL("""CREATE TRIGGER fail_association BEFORE INSERT ON catalogue_evidence
                BEGIN SELECT RAISE(ABORT, 'test'); END""")
            assertTrue(runCatching { db.confirmAssociation(current) }.isFailure)
            assertNull(db.association().read())
            sql.execSQL("DROP TRIGGER fail_association")
            db.confirmAssociation(current)
            assertTrue(runCatching { db.confirmAssociation(current) }.isFailure)
            assertEquals(queued, db.pending().all())
        }
    }

    @Test fun rejectReplacementAndRestore() = runBlocking {
        exercise { db ->
            db.installAssociated(downloadFixture(catalogueFixture {
                it.getJSONArray("deletions").put(JSONObject().put("kind", "TICKET").put("key", "OLD")
                    .put("generation", UUID.randomUUID().toString()).put("clientCode", "DSP"))
            }))
            val before = db.association().read()
            for (key in listOf("restoreId", "datasetId", null)) {
                val changed = downloadFixture(catalogueFixture(revisedCatalogue()) {
                    if (key != null) it.put(key, UUID.randomUUID().toString())
                })
                val outcome = db.receive(changed) as CatalogueResult.Blocked
                assertEquals(if (key == "datasetId") timesheet.shared.CatalogueDecision.RECONNECT
                    else timesheet.shared.CatalogueDecision.REVIEW, outcome.decision)
                assertEquals(1, db.association().history().size)
                assertEquals(before, db.association().read())
                assertEquals(5, db.projects().projects().size)
            }
        }
    }

    @Test fun retainTicketAndImportIndependentProject() = runBlocking {
        exercise { db ->
            db.installAssociated(downloadFixture())
            val before = db.tickets().all().first { it.number == "001" }
            val next = downloadFixture(catalogueFixture(revisedCatalogue()) {
                val ticket = it.getJSONArray("tickets").getJSONObject(1)
                val marker = JSONObject().put("kind", "TICKET").put("key", "001")
                    .put("generation", ticket.getString("generation")).put("clientCode", "DSP")
                it.getJSONArray("deletions").put(marker)
                ticket.put("generation", UUID.randomUUID().toString()).put("revision", 0).put("summary", "Different")
            })
            repeat(2) {
                val plan = (db.receive(next) as CatalogueResult.Applied).plan
                assertTrue("ticket/001" in plan.deferred)
                assertEquals(before, db.tickets().all().first { it.number == "001" })
                assertEquals(6, db.projects().projects().size)
                assertEquals("ticket/001", db.association().history().single().removed.record)
            }
        }
    }
}
