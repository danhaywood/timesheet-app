package com.danhaywood.timesheetapp

import androidx.test.platform.app.InstrumentationRegistry
import java.util.UUID
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import timesheet.shared.MyCatalogueRequest

class CatalogueSyncTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val name = "pass-${UUID.randomUUID()}"
    private lateinit var db: TimesheetDatabase
    private var writable = true
    private var accepted = false
    private var restore: String? = null
    private var dataset: String? = null
    private val writes = mutableListOf<String>()
    private var response = "ACCEPTED"

    private fun bytes() = catalogueFixture { data ->
        data.put("writable",writable)
        restore?.let { data.put("restoreId",it) }
        dataset?.let { data.put("datasetId",it) }
        if (accepted) data.getJSONArray("projects").getJSONObject(0).put("description","Offline").put("revision",2)
    }

    private val transport = MobileTransport { request ->
        val body = okio.Buffer().also { request.body!!.writeTo(it) }.readUtf8()
        if (body == MyCatalogueRequest.body()) MobileReply(200,bytes()) else {
            writes += body
            val c = JSONObject(JSONObject(body).getJSONObject("variables").getString("input"))
            assertEquals("TDA1",c.getString("key"))
            assertEquals("Offline",c.getJSONObject("values").getString("description"))
            if (response == "LOST" || response == "ACCEPTED") accepted = true
            if (response == "DENY") MobileReply(403)
            else if (response == "LOST") MobileReply(503)
            else if (response == "INVALID") MobileReply(200,"{}".toByteArray())
            else {
                c.remove("parent")
                c.remove("values")
                if (response == "MISMATCH") c.put("operation",UUID.randomUUID().toString())
                val conflict = response in listOf("CONFLICT","REJECTED")
                c.put("status",if (conflict) response else "ACCEPTED")
                    .put("reason",if (conflict) "STALE" else JSONObject.NULL)
                    .put("revision",if (conflict) JSONObject.NULL else 2)
                if (conflict) c.put("generation",JSONObject.NULL)
                val data = JSONObject().put("timesheet_WeeklyEditor__applyCatalogueChange",c.toString())
                MobileReply(200,JSONObject().put("data",data).toString().toByteArray())
            }
        }
    }

    private suspend fun pass(): CatalogueSync {
        val sync = CatalogueSync(db,transport) {}
        assertNull(sync.run(downloadFixture(bytes())))
        return sync
    }

    private fun exercise(test: suspend () -> Unit) = runBlocking {
        db = TimesheetDatabase.open(context,name)
        try {
            db.installAssociated(downloadFixture())
            val store = RoomDayStore(db)
            val project = store.observe(setupMonday).first().projects.single { it.code == "TDA1" }
            store.saveProject(project,project.copy(description = "Offline"))
            test()
        } finally { db.close(); context.deleteDatabase(name) }
    }

    @Test fun catalogueUploadsWhenActivityAccessIsUnavailableOrReadOnly() = exercise {
        val store = RoomDayStore(db)
        val before = store.observe(setupMonday).first()
        val p = before.projects.single { it.code == "TDA1" }
        store.save(before,listOf(Allocation(p,540,600)))
        val initial = downloadFixture(bytes())
        var activityReply = MobileReply(403)
        val combined = MobileTransport { request ->
            val body = okio.Buffer().also { request.body!!.writeTo(it) }.readUtf8()
            when {
                "MyWeek" in body -> MobileReply(200,mobileFixture().toByteArray())
                "MyActivity" in body -> activityReply
                else -> transport.post(request)
            }
        }
        val sync = CatalogueSync(db,combined) {}
        assertNull(sync.exchange(initial,setupMonday))
        assertEquals(1,sync.report.uploads.size)
        assertTrue(sync.report.activities!!.status.contains("unavailable"))
        assertEquals(1,db.pending().all().size)
        activityReply = initial.page().reply()
        val retry = CatalogueSync(db,combined) {}
        assertNull(retry.exchange(downloadFixture(bytes()),setupMonday))
        assertTrue(retry.report.activities!!.status.contains("Read only"))
        assertEquals(1,db.pending().all().size)
        assertEquals(1,writes.size)
    }

    @Test fun favouriteDoesNotRescheduleOrChangePendingPayload() = exercise {
        val queue = db.pending().all()
        val state = db.syncState()
        val projects = db.projects().projects()
        val project = projects.single { it.code == "TDA1" }
        withTimeout(5000) {
            val screen = WorkingTimeline(RoomDayStore(db),this)
            screen.start()
            try {
                // This Room test has no Compose frame clock to publish snapshot notifications.
                while (!screen.editable || screen.favourites.busy) delay(10)
                val day = screen.day!!
                screen.openProjects()
                screen.favourites.toggle(day.projects.single { it.code == "TDA1" })
                screen.backFromProjects()
                assertNotNull(screen.manager)
                while (screen.favourites.busy) delay(10)
                screen.backFromProjects()
                assertNull(screen.manager)
                assertEquals(project.id,day.activeProjects.first().id.toString())
                assertTrue(day.isFavourite(day.activeProjects.first()))
            } finally {
                screen.stop()
            }
        }
        assertEquals(projects,db.projects().projects())
        assertEquals(queue,db.pending().all())
        assertEquals(state,db.syncState())
        assertEquals(setOf("project/TDA1"),pass().report.uploads)
        assertTrue(pass().report.changed.isEmpty())
        assertEquals(1,writes.size)
        val command = JSONObject(JSONObject(writes.single()).getJSONObject("variables").getString("input"))
        val values = command.getJSONObject("values")
        assertEquals(project.position,values.getInt("palettePosition"))
        assertEquals(setOf("name","colour","description","active","aliases","palettePosition"),
            values.keys().asSequence().toSet())
        assertTrue(db.pending().all().isEmpty())
    }

    @Test fun rejectedInputIsNotRepeated() = exercise {
        response = "REJECTED"
        repeat(3) { assertTrue("project/TDA1" in pass().report.held) }
        assertEquals(1,writes.size)
    }

    @Test fun replayAfterLostReply() = exercise {
        response = "LOST"
        val sync = CatalogueSync(db, transport) {}
        assertTrue(runCatching { sync.run(downloadFixture(bytes())) }.isFailure)
        assertTrue("project/TDA1" in sync.report.held)
        db.close()
        db = TimesheetDatabase.open(context,name)
        writable = false
        pass()
        assertEquals(1,writes.size)
        assertEquals(1,db.pending().all().size)
        writable = true
        response = "ACCEPTED"
        assertEquals(1,pass().report.uploads.size)
        assertEquals(writes[0],writes[1])
        assertTrue(db.pending().all().isEmpty())
        assertTrue(pass().report.changed.isEmpty())
        assertEquals(2,writes.size)
    }

    @Test fun mismatchedReceiptAndChangedHistory() = exercise {
        response = "MISMATCH"
        assertTrue(runCatching { pass() }.isFailure)
        restore = UUID.randomUUID().toString()
        val review = CatalogueSync(db,transport) {}.run(downloadFixture(bytes()))
        assertNotNull(review)
        db.confirmAssociation(requireNotNull(review))
        assertEquals("Awaiting verified reply",pass().report.held["project/TDA1"])
        dataset = UUID.randomUUID().toString()
        assertTrue(runCatching { pass() }.isFailure)
        assertEquals(1,writes.size)
        assertEquals(1,db.pending().all().size)
        assertEquals(1,db.sync().uncertain().size)
    }

    @Test fun denialAndMalformedReplyKeepFrozenRequest() = exercise {
        for (failure in listOf("DENY", "INVALID")) {
            response = failure
            assertTrue(runCatching { pass() }.isFailure)
            assertEquals(1,db.sync().uncertain().size)
            assertEquals(1,db.pending().all().size)
        }
        assertEquals(1,writes.distinct().size)
    }

    @Test fun staleParentGetsFreshPreconditionAndOperation() = exercise {
        val initial = downloadFixture()
        val parent = initial.generations.getValue("client/DSP")
        val newer = catalogueFixture { data ->
            data.put("writable",true)
            val clients = data.getJSONArray("clients")
            for (i in 0 until clients.length()) {
                val c = clients.getJSONObject(i)
                if (c.getString("generation") == parent) c.put("revision",10)
            }
        }
        val stale = MobileTransport { request ->
            val body = okio.Buffer().also { request.body!!.writeTo(it) }.readUtf8()
            if (body == MyCatalogueRequest.body()) MobileReply(200,newer) else transport.post(request)
        }
        response = "CONFLICT"
        CatalogueSync(db,stale) {}.run(downloadFixture(bytes()))
        val commands = writes.map { JSONObject(JSONObject(it).getJSONObject("variables").getString("input")) }
        assertEquals(2,commands.size)
        assertNotEquals(commands.first().getString("operation"),commands.last().getString("operation"))
        assertEquals(10,commands.last().getJSONObject("parent").getInt("revision"))
    }

    @Test fun bindingChangedBeforeReceipt() = exercise {
        val sync = CatalogueSync(db,transport) { check(writes.isEmpty()) }
        assertTrue(runCatching { sync.run(downloadFixture(bytes())) }.isFailure)
        assertEquals(1,writes.size)
        assertEquals(1,db.sync().uncertain().size)
        assertEquals(1,db.pending().all().size)
    }

    @Test fun boundedReplanUsesNewId() = exercise {
        response = "CONFLICT"
        assertEquals("STALE",pass().report.held["project/TDA1"])
        assertEquals(2,writes.distinct().size)
        assertEquals(1,db.pending().all().size)
        assertTrue(db.sync().uncertain().isEmpty())
    }

    @Test fun regressedRevisionNeedsReadOnlyReview() = exercise {
        val older = downloadFixture(catalogueFixture {
            it.put("writable",true)
            it.getJSONArray("projects").getJSONObject(0).put("revision",0)
        })
        val review = CatalogueSync(db,transport) {}.run(older)!!
        assertTrue(review.recoveryBlocked)
        assertTrue(runCatching { db.confirmAssociation(review) }.isFailure)
        assertTrue(writes.isEmpty())
    }

    @Test fun publishUnusedProjectThenRecoverPartialPass() = exercise {
        val store = RoomDayStore(db)
        val client = db.projects().clients().single { it.code == "DSP" }.client()
        val project = Project(UUID.randomUUID(),"EXAMPLE",0xff345678.toInt(),client = client)
        store.saveProject(null,project)
        var saved: JSONObject? = null
        var correction = false
        fun server() = catalogueFixture { data ->
            data.put("writable",true)
            if (accepted) data.getJSONArray("projects").getJSONObject(0).put("description","Offline").put("revision",2)
            saved?.let {
                val copy = JSONObject(it.toString())
                if (correction) copy.put("description","Corrected").put("revision",1)
                data.getJSONArray("projects").put(copy)
            }
        }
        val service = MobileTransport { request ->
            val text = okio.Buffer().also { request.body!!.writeTo(it) }.readUtf8()
            if (text == MyCatalogueRequest.body()) MobileReply(200,server()) else {
                val c = JSONObject(JSONObject(text).getJSONObject("variables").getString("input"))
                if (c.getString("key") != "EXAMPLE") transport.post(request) else {
                    assertNull(saved)
                    assertEquals("CREATE",c.getString("action"))
                    val generation = UUID.randomUUID().toString()
                    saved = (c.remove("values") as JSONObject).put("projectCode","EXAMPLE")
                        .put("clientCode",(c.remove("parent") as JSONObject).getString("clientCode"))
                        .put("generation",generation).put("revision",0)
                    c.put("generation",generation).put("revision",0).put("status","ACCEPTED").put("reason",JSONObject.NULL)
                    val data = JSONObject().put("timesheet_WeeklyEditor__applyCatalogueChange",c.toString())
                    MobileReply(200,JSONObject().put("data",data).toString().toByteArray())
                }
            }
        }
        response = "LOST"
        val first = CatalogueSync(db,service) {}
        assertTrue(runCatching { first.run(downloadFixture(server())) }.isFailure)
        assertEquals(setOf("project/EXAMPLE"),first.report.uploads)
        assertTrue("project/TDA1" in first.report.held)
        assertEquals(1,db.pending().all().size)
        response = "ACCEPTED"
        correction = true
        repeat(2) {
            val sync = CatalogueSync(db,service) {}
            assertNull(sync.run(downloadFixture(server())))
            if (it == 1) assertTrue(sync.report.changed.isEmpty())
        }
        assertTrue(db.pending().all().isEmpty())
        assertEquals("Corrected",db.projects().projects().single { it.id == project.id.toString() }.description)
    }
}
