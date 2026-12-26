package com.danhaywood.timesheetapp

import kotlinx.coroutines.flow.first
import kotlinx.serialization.json.Json
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import timesheet.shared.*
import java.util.UUID

internal fun BookingAttempt.accepted(vararg rows: SyncedBooking): ActivityReceipt {
    val c = command()
    val revision = c.edit.base.revision + 1
    return ActivityReceipt(c.datasetId,c.restoreId,c.ownerId,c.activityId,operation,c.edit.kind,"accepted",revision,
        DayBase(c.edit.base.date,true,revision,rows.map { EntryBase(it.id,it.version,it.project,it.start,
            it.seconds,it.notes,"",it.ticketNumbers) }))
}

internal fun ActivityPage.reply(): MobileReply {
    val key = if (previous == null) "myActivitySnapshot" else "myActivityChanges"
    val editor = JSONObject().put(key,Json.encodeToString(ActivityPage.serializer(),this))
    val simple = JSONObject().put("timesheet_WeeklyEditor",editor)
    return MobileReply(200,JSONObject().put("data",JSONObject().put("simple",simple)).toString().toByteArray())
}

class ActivityDeliveryTest {
    private val date = setupMonday.toString()
    @Test fun replayBeforeWebCorrectionAndUndo() = activityTest { c ->
        val store = RoomDayStore(this)
        val empty = store.observe(setupMonday).first()
        val project = empty.projects.single { it.code == "TDA1" }
        val row = c.booking(1,600,origin = "ANDROID")
        store.save(empty,listOf(Allocation(project,600,660,"Capture",UUID.fromString(row.id))))
        val initial = c.page()
        receiveActivities(c,null,initial)
        val attempt = freezeBooking(c,true,emptyMap(),SyncReport())!!
        assertEquals(0,pending().acknowledge(pending().head()!!.operation))
        val before = store.observe(setupMonday).first()
        store.restore(before,emptyList())
        assertEquals(2,pending().count().first())
        assertTrue(runCatching { finishBooking(attempt,attempt.accepted(row).copy(operation = "wrong")) }.isFailure)
        assertEquals(attempt,activities().uncertain().single())
        repeat(2) { finishBooking(attempt,attempt.accepted(row)) }
        assertTrue(activities().local().isEmpty())
        assertEquals(1,pending().count().first())
        val next = c.page(ActivityDay(date,2,listOf(row.copy(version = 2,notes = "web")),emptyList()),
            previous = initial.cursor)
        receiveActivities(c,initial.cursor,next)
        assertEquals("web",activities().local().single().description)
        assertEquals("Deleted",sync().history().first().single().local)
        assertEquals(0,pending().count().first())
    }

    @Test fun expiredCursorReadOnlyThenUnsupported() = activityTest { c ->
        val initial = c.page()
        receiveActivities(c,null,initial)
        val store = RoomDayStore(this)
        val empty = store.observe(setupMonday).first()
        store.save(empty,listOf(Allocation(empty.projects.first { it.code == "TDA1" },600,660,"Capture")))
        val day = ActivityDay(date,1,listOf(c.booking(1,600)),emptyList())
        val snapshot = c.page(day)
        val sync = ActivitySync(this,MobileTransport { request ->
            val body = okio.Buffer().also { request.body!!.writeTo(it) }.readUtf8()
            when {
                "MyWeek" in body -> MobileReply(200,mobileFixture().toByteArray())
                "MyActivityChanges" in body -> MobileReply(200,"""{"errors":[{"message":"expired"}]}""".toByteArray())
                "MyActivitySnapshot" in body -> snapshot.reply()
                else -> error(body)
            }
        }) {}
        sync.run(c,setupMonday)
        assertEquals(2,activities().local().size)
        assertEquals(1,sync.report.held.size)
        assertTrue(sync.warnings.any { "Overlapping" in it })
        assertTrue(activities().uncertain().isEmpty())
        assertEquals(snapshot.cursor,activities().feed(c.identity.scopeKey())!!.cursor)
    }

    @Test fun pairedCommandAndMembership() = activityTest { c ->
        val a = c.booking(1,600).copy(ticketNumbers = listOf("WI#001"),
            ticketGenerations = listOf(c.generations.getValue("ticket/WI#001")))
        val b = c.booking(2,660)
        val initial = c.page(ActivityDay(date,1,listOf(a,b),emptyList()))
        receiveActivities(c,null,initial)
        val store = RoomDayStore(this)
        val before = store.observe(setupMonday).first()
        val (x,y) = before.entries
        store.save(before,listOf(x.copy(end = 675),y.copy(start = 675)))
        val attempt = freezeBooking(c,true,emptyMap(),SyncReport())!!
        assertEquals(40500,attempt.command().edit.boundary)
        assertEquals(b.id,attempt.command().edit.right)
        val l = a.copy(seconds = 4500,version = 2)
        val r = b.copy(start = 40500,seconds = 2700,version = 2)
        finishBooking(attempt,attempt.accepted(l,r))
        val next = c.page(ActivityDay(date,2,listOf(l,r),emptyList()),previous = initial.cursor)
        receiveActivities(c,initial.cursor,next)
        val state = store.observe(setupMonday).first()
        val (left,right) = state.entries
        store.save(state,listOf(left.copy(links = emptySet()),right.copy(links = left.links)))
        val transfer = freezeBooking(c,true,emptyMap(),SyncReport())!!
        assertEquals(LinkTransfer("WI#001",b.id),transfer.command().edit.transfer)
        assertEquals(DayPatch(),transfer.command().edit.patch)
    }

    @Test fun createBeforeBoundaryThenApplyWebOverride() = activityTest { c ->
        val a = c.booking(1,600)
        val b = c.booking(2,660,origin = "ANDROID")
        val initial = c.page(ActivityDay(date,1,listOf(a),emptyList()))
        receiveActivities(c,null,initial)
        val store = RoomDayStore(this)
        val state = store.observe(setupMonday).first()
        val l = state.entries.single()
        val r = Allocation(l.project,660,720,"Capture",UUID.fromString(b.id))
        store.save(state,listOf(l,r))
        store.save(store.observe(setupMonday).first(),listOf(l.copy(end = 675),r.copy(start = 675)))
        val shortened = a.copy(seconds = 2700,version = 2)
        val change = c.page(ActivityDay(date,2,listOf(shortened),emptyList()),previous = initial.cursor)
        receiveActivities(c,initial.cursor,change)
        assertEquals(2,activities().local().size)
        val create = freezeBooking(c,true,emptyMap(),SyncReport())!!
        assertEquals(Field.Set(39600),create.command().edit.patch!!.start)
        finishBooking(create,create.accepted(shortened,b))
        assertEquals(1,pending().all().size)
        receiveActivities(c,change.cursor,c.page(ActivityDay(date,3,listOf(shortened,b),emptyList()),previous = change.cursor))
        assertEquals(listOf(600,660),timesheet().entries(date).map { it.start })
        assertEquals(0,pending().all().size)
    }

    @Test fun preserveMembershipAcrossConflictThenExplicitlyClear() = activityTest { c ->
        val a = c.booking(1,600).copy(ticketNumbers = listOf("WI#001"),
            ticketGenerations = listOf(c.generations.getValue("ticket/WI#001")))
        val first = c.page(ActivityDay(date,1,listOf(a),emptyList()))
        receiveActivities(c,null,first)
        val store = RoomDayStore(this)
        val state = store.observe(setupMonday).first()
        store.save(state,listOf(state.entries.single().copy(end = 675)))
        val attempt = freezeBooking(c,true,emptyMap(),SyncReport())!!
        assertEquals(Field.Unchanged,attempt.command().edit.patch!!.ticketNumbers)
        val web = a.copy(version = 2,notes = "Web")
        finishBooking(attempt,attempt.accepted(web).copy(status = "conflict"))
        val page = c.page(ActivityDay(date,2,listOf(web),emptyList()),previous = first.cursor)
        assertEquals(1,receiveActivities(c,first.cursor,page).merges.size)
        val retry = freezeBooking(c,true,emptyMap(),SyncReport())!!
        assertNotEquals(attempt.operation,retry.operation)
        assertEquals(Field.Unchanged,retry.command().edit.patch!!.notes)
        val accepted = web.copy(version = 3,seconds = 4500)
        finishBooking(retry,retry.accepted(accepted))
        receiveActivities(c,page.cursor,c.page(ActivityDay(date,3,listOf(accepted),emptyList()),previous = page.cursor))
        val merged = store.observe(setupMonday).first()
        assertEquals("Web",merged.entries.single().description)
        store.save(merged,listOf(merged.entries.single().copy(links = emptySet())))
        assertEquals(Field.Set(emptyList<String>()),freezeBooking(c,true,emptyMap(),SyncReport())!!.command().edit.patch!!.ticketNumbers)
    }

    @Test fun reviewedRestoreRequiresMatchingActivityEvidence() = activityTest { c ->
        val a = c.booking(1,600)
        val b = c.booking(2,660)
        receiveActivities(c,null,c.page(ActivityDay(date,1,listOf(a,b),emptyList())))
        val restored = downloadFixture(catalogueFixture(mobileFixture().replace("BA-CM","DP-CP-UPGDT")) {
            it.put("restoreId",UUID.randomUUID().toString())
        })
        confirmAssociation(compare(restored))
        val day = ActivityDay(date,1,listOf(a,b.copy(notes = "Other")),emptyList())
        val result = receiveActivities(restored,null,restored.page(day))
        assertEquals(setOf("entry/" + b.id),result.held.keys)
        assertEquals("Capture",timesheet().entries(date).last().description)
    }

    @Test fun adjacentBoundariesUseSuccessiveDayRevisions() = activityTest { c ->
        val a = c.booking(1,600)
        val b = c.booking(2,660)
        val last = c.booking(3,720)
        val initial = c.page(ActivityDay(date,1,listOf(a,b,last),emptyList()))
        receiveActivities(c,null,initial)
        val store = RoomDayStore(this)
        val state = store.observe(setupMonday).first()
        val (x,y,z) = state.entries
        store.save(state,listOf(x.copy(end = 675),y.copy(start = 675),z))
        store.save(store.observe(setupMonday).first(),listOf(x.copy(end = 675),
            y.copy(start = 675,end = 735),z.copy(start = 735)))
        val first = freezeBooking(c,true,emptyMap(),SyncReport())!!
        assertEquals(40500,first.command().edit.boundary)
        val entries = listOf(a.copy(seconds = 4500,version = 2),b.copy(start = 40500,seconds = 2700,version = 2),last)
        finishBooking(first,first.accepted(*entries.toTypedArray()))
        assertEquals(1,pending().all().size)
        receiveActivities(c,initial.cursor,c.page(ActivityDay(date,2,entries,emptyList()),previous = initial.cursor))
        val second = freezeBooking(c,true,emptyMap(),SyncReport())!!
        assertEquals(44100,second.command().edit.boundary)
        assertEquals(2L,second.command().edit.base.revision)
        assertEquals(b.id,second.command().activityId)
    }
}
