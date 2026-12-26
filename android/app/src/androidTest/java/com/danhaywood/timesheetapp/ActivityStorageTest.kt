package com.danhaywood.timesheetapp

import androidx.test.platform.app.InstrumentationRegistry
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import timesheet.shared.*

internal fun CatalogueDownload.booking(index: Int, start: Int, code: String = "TDA1", notes: String = "Capture",
    origin: String = "WEB") = SyncedBooking("00000000-0000-4000-8000-" + index.toString().padStart(12,'0'),
    1,origin,code,generations.getValue("project/$code"),start*60,3600,notes,emptyList(),emptyList())

internal fun CatalogueDownload.page(vararg days: ActivityDay, previous: String? = null, writable: Boolean = false) =
    ActivityPage(identity.datasetId,identity.restoreId,identity.ownerId,writable,previous,
        UUID.randomUUID().toString(),false,days.toList())

internal fun activityTest(block: suspend TimesheetDatabase.(CatalogueDownload) -> Unit) = runBlocking {
    val context = InstrumentationRegistry.getInstrumentation().targetContext
    val name = "bookings-" + UUID.randomUUID()
    val db = TimesheetDatabase.open(context,name)
    try {
        val catalogue = downloadFixture(catalogueFixture(mobileFixture().replace("BA-CM","DP-CP-UPGDT")))
        db.installAssociated(catalogue)
        db.block(catalogue)
    } finally {
        db.close()
        context.deleteDatabase(name)
    }
}

class ActivityStorageTest {
    private val date = setupMonday.plusDays(6)
    private fun day(vararg rows: SyncedBooking, revision: Long = 1, deleted: List<String> = emptyList()) =
        ActivityDay(date.toString(),revision,rows.toList(),deleted)

    @Test fun webOverlapFixture() = activityTest { c ->
        val capture = c.booking(1,600,origin = "ANDROID")
        val web = c.booking(2,630,"DP-CP-UPGDT","Correction")
        receiveActivities(c,null,c.page(day(capture,web)))
        val store = RoomDayStore(this)
        val state = store.observe(date).first()
        val editor = TimelineDay(state.entries,state.projects,initialBook = state.book)
        val (left,right) = editor.entries
        val lanes = bookingLanes(editor.entries.map { it.booking() })
        assertEquals(0,lanes.getValue(capture.id).index)
        assertEquals(1,lanes.getValue(web.id).index)
        assertEquals(ActivityOrigin.ANDROID,left.origin)
        assertEquals(ActivityOrigin.WEB,right.origin)
        assertEquals(30,left.booking().intersection(right.booking()))
        assertEquals(0,pending().count().first())
        assertNull(editor.save(right.copy(start = 660,end = 720)))
        store.save(state,editor.entries)
        val fixed = store.observe(date).first().entries
        assertEquals(listOf(capture.id,web.id),fixed.map { it.id.toString() })
        assertFalse(bookingLanes(fixed.map { it.booking() }).values.any { it.overlaps })
        assertEquals(false,fixed.first().ready)
    }

    @Test fun interruptedSnapshotAndDeletionRaces() = activityTest { c ->
        val a = c.booking(1,600)
        val b = c.booking(2,660)
        val page = c.page(day(a,b))
        var calls = 0
        assertTrue(runCatching { receiveActivities(c,null,page) { check(++calls < 2) } }.isFailure)
        assertNull(activities().feed(c.identity.scopeKey()))
        assertTrue(activities().local().isEmpty())
        receiveActivities(c,null,page)
        assertTrue(receiveActivities(c,null,page).changed.isEmpty())
        val store = RoomDayStore(this)
        val before = store.observe(date).first()
        store.save(before,listOf(before.entries.last().copy(description = "phone")))
        val update = c.page(day(a.copy(notes = "web",version = 2),revision = 2,deleted = listOf(b.id)))
        assertEquals(2,receiveActivities(c,page.cursor,update).corrections.size)
        assertEquals("web",activities().local().single().description)
        assertEquals(0,pending().count().first())
        assertTrue(runCatching { receiveActivities(c,null,page) }.isFailure)
        assertTrue(receiveActivities(c,update.cursor,c.page()).held.isNotEmpty())
        assertEquals(2,sync().history().first().size)
        assertEquals("web",activities().local().single().description)
    }

    @Test fun webBoundaryWinsBothHalvesAndKeepsIndependentNotes() = activityTest { c ->
        val a = c.booking(1,600)
        val b = c.booking(2,660)
        val page = c.page(day(a,b))
        receiveActivities(c,null,page)
        val next = c.page(day(a.copy(seconds = 2700,version = 2),b,revision = 2),previous = page.cursor)
        val store = RoomDayStore(this)
        val before = store.observe(date).first()
        store.save(before,listOf(before.entries.first().copy(end = 675,description = "phone"),
            before.entries.last().copy(start = 675)))
        receiveActivities(c,page.cursor,next)
        val (left,right) = store.observe(date).first().entries
        assertEquals(645,left.end)
        assertEquals(660,right.start)
        assertEquals("phone",left.description)
        assertEquals(1,pending().count().first())
        assertEquals(2,sync().history().first().size)
    }

    @Test fun lastWebChangeCannotLeaveHalfOfEarlierPair() = activityTest { c ->
        val a = c.booking(1,600)
        val b = c.booking(2,660)
        val last = c.booking(3,720)
        val initial = c.page(day(a,b,last))
        receiveActivities(c,null,initial)
        val store = RoomDayStore(this)
        val state = store.observe(date).first()
        val (x,y,z) = state.entries
        store.save(state,listOf(x.copy(end = 675),y.copy(start = 675),z))
        store.save(store.observe(date).first(),listOf(x.copy(end = 675),
            y.copy(start = 675,end = 735),z.copy(start = 735)))
        val change = c.page(day(a,b,last.copy(seconds = 2700,version = 2),revision = 2),previous = initial.cursor)
        assertEquals(3,receiveActivities(c,initial.cursor,change).corrections.size)
        assertEquals(listOf(660,720,765),store.observe(date).first().entries.map { it.end })
        assertTrue(pending().all().isEmpty())
    }
}
