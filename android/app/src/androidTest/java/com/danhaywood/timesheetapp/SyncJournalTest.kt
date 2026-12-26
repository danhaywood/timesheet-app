package com.danhaywood.timesheetapp

import androidx.room.withTransaction
import androidx.test.platform.app.InstrumentationRegistry
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import timesheet.shared.CatalogueParent
import timesheet.shared.CatalogueReceipt

class SyncJournalTest {
    @Test fun upgradeAndResumeMixedSave() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val name = "journal-${UUID.randomUUID()}"
        var db = TimesheetDatabase.open(context, name)
        try {
            val initial = downloadFixture()
            db.installAssociated(initial)
            val store = RoomDayStore(db)
            val before = store.observe(setupMonday).first()
            val project = before.projects.single { it.code == "TDA1" }
            val ticket = Ticket(project.client!!.id, "NEW-2")
            store.saveWithTickets(before, listOf(Allocation(project, 540, 600,
                links = setOf(TicketLink(ticket.id)))), listOf(ticket))
            val row = db.pending().all().single()
            val association = db.association().read()
            val evidence = db.association().evidence()
            db.close()
            context.openOrCreateDatabase(name, 0, null).use { old ->
                for (table in listOf("sync_state","activity_feed","activity_day","activity_base","activity_attempt","catalogue_attempt","catalogue_resolution","catalogue_correction"))
                    old.execSQL("DROP TABLE $table")
                old.version = 16
            }
            db = TimesheetDatabase.open(context,name)
            assertEquals(association,db.association().read())
            assertEquals(evidence,db.association().evidence())
            assertEquals(row,db.pending().head())
            val key = "ticket/NEW-2"
            val parent = CatalogueParent("DSP",initial.generations.getValue("client/DSP"),1)
            val payload = """{"clientCode":"DSP","number":"NEW-2","title":"","description":""}"""
            val command = catalogueCommand(initial.identity,key,fields(payload),null,null,parent)
            val attempt = db.withTransaction { db.freeze(key,command,payload,setOf(row.operation)) }
            assertNull(db.pending().dispatch())
            assertEquals(0, db.pending().acknowledge(row.operation))
            db.close()
            db = TimesheetDatabase.open(context,name)
            assertEquals(command,db.sync().uncertain().single().command())
            val receipt = CatalogueReceipt(command.operation,command.ownerId,command.datasetId,command.restoreId,
                command.kind,command.key,command.action,"ACCEPTED",UUID.randomUUID().toString(),0,null)
            repeat(2) { db.finish(attempt,receipt) }
            db.close()
            context.openOrCreateDatabase(name, 0, null).use { old ->
                for (table in listOf("sync_state","activity_feed","activity_day","activity_base","activity_attempt"))
                    old.execSQL("DROP TABLE $table")
                old.version = 17
            }
            db = TimesheetDatabase.open(context,name)
            assertEquals(association,db.association().read())
            assertEquals(receipt.generation,db.association().evidence().single { it.record == key }.generation)
            assertEquals(1,db.activities().local().size)
            assertEquals(1,db.pending().count().first())
            assertEquals(row.operation,db.pending().head()!!.operation)
            assertEquals(key,db.sync().resolved().single().record)
            assertTrue(db.sync().uncertain().isEmpty())
            val live = downloadFixture(catalogueFixture { data ->
                data.getJSONArray("tickets").put(org.json.JSONObject().put("ticketNumber","NEW-2")
                    .put("clientCode","DSP").put("revision",0).put("generation",receipt.generation)
                    .put("summary","").put("description",""))
            })
            db.receiveActivities(live,null,live.page())
            val booking = db.freezeBooking(live,true,emptyMap(),SyncReport())!!
            assertEquals(receipt.generation,booking.command().generations["T/NEW-2"])
            assertEquals(row.operation,db.pending().head()!!.operation)
            db.close()
            context.openOrCreateDatabase(name, 0, null).use { old ->
                old.execSQL("DROP TABLE sync_state")
                old.version = 18
            }
            db = TimesheetDatabase.open(context,name)
            assertEquals(booking,db.activities().uncertain().single())
            assertNull(db.status().read())
            assertNotNull(db.activities().feed(live.identity.scopeKey()))
            assertEquals(association,db.association().read())
            assertEquals(row.operation,db.pending().head()!!.operation)
            val entry = live.booking(1,540,origin = "ANDROID").copy(id = booking.command().activityId,
                notes = "",ticketNumbers = listOf("NEW-2"),ticketGenerations = listOf(receipt.generation!!))
            db.finishBooking(booking,booking.accepted(entry))
            assertEquals(0,db.pending().count().first())
        } finally { db.close(); context.deleteDatabase(name) }
    }
}
