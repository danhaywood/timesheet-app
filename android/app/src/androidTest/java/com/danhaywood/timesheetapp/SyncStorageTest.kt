package com.danhaywood.timesheetapp

import androidx.test.platform.app.InstrumentationRegistry
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class SyncStorageTest {
    private fun exercise(block: suspend (TimesheetDatabase, Project) -> Unit) = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val name = "merge-${UUID.randomUUID()}"
        val db = TimesheetDatabase.open(context,name)
        try {
            db.installAssociated(downloadFixture())
            val project = RoomDayStore(db).observe(setupMonday).first().projects.single { it.code == "TDA1" }
            block(db,project)
        } finally { db.close(); context.deleteDatabase(name) }
    }

    @Test fun favouritesFollowIdentityThroughCatalogueChanges() = exercise { db, project ->
        val store = RoomDayStore(db)
        val stars = ProjectFavourites()
        val ids = stars.set(project.id,true)
        suspend fun active() = store.observe(setupMonday).first().projects.filter { it.active }.displayOrder(ids)
        suspend fun refresh(revision: Int, enabled: Boolean) {
            val data = catalogueFixture { catalogue ->
                catalogue.getJSONArray("projects").getJSONObject(0)
                    .put("active",enabled).put("revision",revision).put("palettePosition",95)
            }
            val report = SyncReport()
            assertNull(db.reconcilePass(downloadFixture(data),report,emptyMap(),true))
            assertTrue(report.held.toString(),report.held.isEmpty())
        }
        refresh(2,false)
        assertFalse(active().any { it.id == project.id })
        refresh(3,true)
        assertEquals(project.id,active().first().id)
        assertEquals(95,db.projects().projects().single { it.id == project.id.toString() }.position)
        val replaced = catalogueFixture { catalogue ->
            val old = catalogue.getJSONArray("projects").getJSONObject(0)
            catalogue.getJSONArray("deletions").put(JSONObject().put("kind","PROJECT")
                .put("key",old.getString("projectCode")).put("generation",old.getString("generation"))
                .put("clientCode",old.getString("clientCode")))
            old.put("projectCode","Z-REPLACEMENT").put("generation",UUID.randomUUID().toString())
        }
        assertNull(db.reconcilePass(downloadFixture(replaced),SyncReport(),emptyMap(),true))
        val after = active()
        assertFalse(after.any { it.id == project.id })
        assertFalse(after.single { it.code == "Z-REPLACEMENT" }.id in ids)
        assertEquals(after.sortedBy { it.code },after)
        assertTrue(db.pending().all().isEmpty())
    }

    @Test fun preserveCorrectionAndIndependentColour() = exercise { db, project ->
        val store = RoomDayStore(db)
        val edited = project.copy(description = "Phone", argb = 0xff123456.toInt())
        store.saveProject(project, edited)
        val web = downloadFixture(catalogueFixture(revisedCatalogue()))
        repeat(2) {
            val result = SyncReport()
            assertNull(db.reconcilePass(web,result,emptyMap(),true))
            assertEquals("Catalogue write permission required",result.held["project/TDA1"])
            val row = db.projects().projects().single { it.code == "TDA1" }
            assertEquals(project.id.toString(),row.id)
            assertEquals(edited.argb,row.argb)
            assertEquals("Web",row.description)
            assertEquals("Phone",db.sync().history().first().single().local)
            assertEquals(1,db.pending().count().first())
        }
        val attempt = db.reconcilePass(downloadFixture(catalogueFixture(revisedCatalogue()) {
            it.put("writable",true)
        }),SyncReport(),emptyMap(),true)!!
        assertEquals(2L,attempt.command().revision)
        assertEquals("Web",fields(attempt.payload!!)["description"])
    }

    @Test fun holdMissingAndRemoveOnlyConfirmedUnusedTicket() = exercise { db,_ ->
        val data = catalogueFixture { catalogue ->
            val tickets = catalogue.getJSONArray("tickets")
            val deleted = tickets.remove(0) as JSONObject
            tickets.remove(0)
            catalogue.getJSONArray("deletions").put(JSONObject().put("kind","TICKET")
                .put("key",deleted.getString("ticketNumber")).put("generation",deleted.getString("generation"))
                .put("clientCode",deleted.getString("clientCode")))
        }
        val web = downloadFixture(data)
        val before = db.tickets().all()
        repeat(2) {
            val report = SyncReport()
            db.reconcilePass(web,report,emptyMap(),true)
            assertEquals(1,report.held.size)
            assertEquals(before.size-1,db.tickets().all().size)
            assertTrue(db.pending().all().isEmpty())
        }
    }

    @Test fun keepTicketRecreationSeparate() = exercise { db,_ ->
        val row = db.tickets().all().first()
        val client = db.projects().clients().single { it.id == row.clientId }.client()
        val store = RoomDayStore(db)
        store.changeTicket(client,row.ticket(),true,emptySet())
        store.changeTicket(client,Ticket(client.id,row.number,"Replacement"),false,emptySet())
        val report = SyncReport()
        val snapshot = downloadFixture(catalogueFixture { it.put("writable",true) })
        assertNull(db.reconcilePass(snapshot,report,emptyMap(),true))
        assertEquals("Local key reused", report.held["ticket/" + row.number])
        assertEquals(2,db.pending().all().size)
    }

    @Test fun renameWithoutGrantStillDownloadsChild() = exercise { db,_ ->
        val client = db.projects().clients().single { it.code == "DSP" }.client()
        RoomDayStore(db).saveClient(client,client.copy(name = "Offline name"))
        val data = catalogueFixture {
            val tickets = it.getJSONArray("tickets")
            tickets.put(JSONObject(tickets.getJSONObject(0).toString()).put("clientCode","DSP")
                .put("ticketNumber","TEST-9").put("generation",UUID.randomUUID().toString()))
        }
        val report = SyncReport()
        assertNull(db.reconcilePass(downloadFixture(data),report,emptyMap(),true))
        assertEquals(setOf("client/DSP"),report.held.keys)
        assertEquals(client.id.toString(), db.tickets().all().single { it.number == "TEST-9" }.clientId)
    }

    @Test fun deleteChildBeforeParent() = exercise { db,_ ->
        val snapshot = downloadFixture(catalogueFixture(revisedCatalogue()) {
            it.put("writable",true)
            val projects = it.getJSONArray("projects")
            projects.remove(projects.length()-1)
        })
        db.reconcilePass(snapshot,SyncReport(),emptyMap(),true)
        val client = db.projects().clients().single { it.code == "EXTRA" }.client()
        val ticket = db.tickets().all().single { it.number == "NEW-1" }.ticket()
        val store = RoomDayStore(db)
        store.changeTicket(client,ticket,true,emptySet())
        store.removeClient(client)
        val child = db.reconcilePass(snapshot,SyncReport(),emptyMap(),true)!!
        assertEquals("ticket/NEW-1",child.record)
        assertEquals("DELETE",child.command().action)
        assertEquals("EXTRA",child.command().parent!!.clientCode)
        val c = child.command()
        db.finish(child,timesheet.shared.CatalogueReceipt(c.operation,c.ownerId,c.datasetId,c.restoreId,
            c.kind,c.key,c.action,"ACCEPTED",c.generation,c.revision,null))
        val after = downloadFixture(catalogueFixture(revisedCatalogue()) {
            it.put("writable",true)
            for (name in listOf("projects","tickets")) it.getJSONArray(name).apply { remove(length()-1) }
            it.getJSONArray("deletions").put(JSONObject().put("kind","TICKET").put("key",c.key)
                .put("generation",c.generation).put("clientCode","EXTRA"))
        })
        assertEquals("client/EXTRA",db.reconcilePass(after,SyncReport(),emptyMap(),true)!!.record)
    }
}
