package com.danhaywood.timesheetapp

import androidx.room.Room
import androidx.room.withTransaction
import androidx.test.platform.app.InstrumentationRegistry
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Test

class WeekStorageTest {
    private val runner = InstrumentationRegistry.getInstrumentation()
    private val name = "week-${UUID.randomUUID()}.db"
    private val date = LocalDate.parse("2026-12-20")
    private val dan = UUID.fromString("00000000-0000-0000-0000-000000000001")

    @After fun cleanup() {
        runner.targetContext.deleteDatabase(name)
    }

    private fun fixture(): AndroidWeek {
        val raw = runner.context.assets.open("dan.response.json").bufferedReader().use { it.readText() }
        val sample = raw.replaceFirst(""""persisted":false,"revision":0""",
            """"persisted":true,"revision":9007199254740993""")
            .replaceFirst(""""summary":"Review","description":"Review café rota"""",
                """"summary":null,"description":""""")
        return previewWeek(dan, date.minusDays(6), sample.toByteArray())
    }

    private suspend fun open(block: suspend (TimesheetDatabase) -> Unit) {
        val db = Room.databaseBuilder(runner.targetContext, TimesheetDatabase::class.java, name).build()
        try {
            block(db)
        } finally {
            db.close()
        }
    }

    // Test-only import into a new database without the starter catalogue.
    private suspend fun seed(week: AndroidWeek) {
        open { db ->
            db.withTransaction {
                db.identities().insert(week.owner)
                db.identities().insert(week.references)
                for (client in week.clients) db.projects().insert(client)
                for (project in week.projects) db.projects().insert(project)
                for (alias in week.aliases) db.projects().insert(alias)
                for (ticket in week.tickets) db.tickets().insert(ticket)
                for (day in week.days) {
                    for (entry in day.entries) db.timesheet().insert(entry)
                }
            }
        }
    }

    @Test fun roundTrip() = runBlocking {
        val week = fixture()
        seed(week)
        open { db ->
            assertEquals(week.owner, db.identities().owners().single())
            val refs = db.identities().references(dan.toString()).associateBy { it.record }
            assertEquals(week.references.associateBy { it.record }, refs)
            assertEquals(9007199254740993L, refs.getValue("day/2026-12-14").revision)
            assertNull(refs["day/2026-12-15"])
            assertEquals(week.clients.toSet(), db.projects().clients().toSet())
            assertEquals(week.projects, db.projects().projects())
            assertEquals(week.aliases, db.projects().aliases())
            assertEquals(week.tickets.toSet(), db.tickets().all().toSet())
            assertTrue(week.tickets.first().nullTitle)
            assertFalse(week.tickets.first().nullDescription)
            assertEquals(week.days.last().entries.toSet(), db.timesheet().entries(date.toString()).toSet())
            assertNull(db.pending().head())
        }
    }

    @Test fun protectHiddenTimeAndRetainedLinks() = runBlocking {
        val week = fixture()
        seed(week)
        val first = week.days.last().entries.single { it.start == 600 }
        open { db ->
            val store = RoomDayStore(db)
            db.timesheet().insert(first.copy(id = UUID.randomUUID().toString(), start = 60, end = 75))
            db.timesheet().insert(first.copy(id = UUID.randomUUID().toString(), start = 285, end = 315))
            db.timesheet().update(first.copy(ticketNumbers = "WI#001,001"))
            val before = store.observe(date).first()
            val visible = before.entries
            assertEquals(3, visible.size)
            assertEquals(3, before.context.hidden.size)
            val total = store.totals(java.time.YearMonth.from(date)).first()
            assertEquals(225, total.sumOf { it.minutes })
            val timeline = TimelineDay(visible, before.projects, initialBook = before.book, context = before.context)
            val clash = Allocation(visible.first().project, 300, 315)
            assertNotNull(timeline.save(clash))
            assertTrue(runCatching { store.save(before, listOf(clash) + visible) }.isFailure)
            assertNull(db.pending().head())
            val changed = visible.first().copy(description = "Revised")
            assertNull(timeline.save(changed))
            store.save(before, timeline.entries)
            val edited = store.observe(date).first()
            assertEquals(before.context, edited.context)
            val pending = db.pending().head()!!
            val json = org.json.JSONObject(pending.replacement).getJSONObject("entry/${first.id}")
            assertEquals(1L, json.getJSONObject("dayBase").getLong("revision"))
            assertEquals(week.references.single { it.record == "entry/${first.id}" }.serverId,
                json.getJSONObject("base").getString("id"))
            assertEquals(listOf("WI#001", "001"), (0..1).map { json.getJSONArray("ticketNumbers").getString(it) })
            fixture()
            assertEquals(pending, db.pending().head())
            assertEquals(edited, store.observe(date).first())
            assertEquals(total, store.totals(java.time.YearMonth.from(date)).first())
            timeline.undo()
            store.restore(edited, timeline.entries)
            assertEquals(before, store.observe(date).first())
            assertNull(db.pending().head())
            timeline.redo()
            store.restore(before, timeline.entries)
            assertEquals(pending.replacement, db.pending().head()!!.replacement)
            assertTrue(runCatching { store.save(before, emptyList()) }.isFailure)
        }
        open { db ->
            val day = RoomDayStore(db).observe(date).first()
            assertEquals("Revised", day.entries.first().description)
            assertEquals(ActivityOrigin.WEB, day.entries.first().origin)
            assertEquals(2, day.entries.first().links.size)
            assertEquals(3, day.context.hidden.size)
            assertEquals(week.references.toSet(), day.context.references.values.toSet())
        }
    }

    @Test fun correctAcrossGridEdge() = runBlocking {
        val week = fixture()
        seed(week)
        val base = week.days.last().entries.single { it.start == 600 }
        val early = base.copy(id = UUID.randomUUID().toString(), start = 285, end = 330)
        val capture = base.copy(id = UUID.randomUUID().toString(), start = 300, end = 360,
            origin = ActivityOrigin.ANDROID)
        open { db ->
            db.timesheet().insert(early)
            db.timesheet().insert(capture)
            val store = RoomDayStore(db)
            val before = store.observe(date).first()
            assertNull(db.pending().head())
            val changed = listOf(before.entries.first().copy(start = 315)) + before.entries.drop(1)
            store.save(before, changed)
            val edited = store.observe(date).first()
            val pending = db.pending().head()!!
            assertTrue(runCatching { store.save(edited, before.entries) }.isFailure)
            assertTrue(runCatching { store.save(before, emptyList()) }.isFailure)
            assertEquals(pending, db.pending().head())
            store.restore(edited, before.entries)
            assertNull(db.pending().head())
            store.restore(before, changed)
            assertEquals(pending.replacement, db.pending().head()!!.replacement)
        }
        open { db ->
            val day = RoomDayStore(db).observe(date).first()
            assertTrue(early in day.context.hidden)
            assertEquals(capture.copy(start = 315), db.timesheet().entries(date.toString()).single { it.id == capture.id })
            assertEquals(315, day.entries.first().start)
        }
    }

    @Test fun rollbackThenResize() = runBlocking {
        seed(fixture())
        open { db ->
            val store = RoomDayStore(db)
            val before = store.observe(date).first()
            val entry = before.entries.first()
            assertEquals(true, entry.ready)
            val next = listOf(entry.copy(end = entry.end - 15)) + before.entries.drop(1)
            val sql = db.openHelper.writableDatabase
            sql.execSQL("""CREATE TRIGGER reject_queue BEFORE INSERT ON pending_edits
                BEGIN SELECT RAISE(ABORT, 'queue failure'); END""")
            assertTrue(runCatching { store.save(before, next) }.isFailure)
            assertEquals(before, store.observe(date).first())
            assertNull(db.pending().head())
            sql.execSQL("DROP TRIGGER reject_queue")
            store.save(before, next)
            val saved = store.observe(date).first().entries.first()
            assertEquals(entry.links, saved.links)
            assertEquals(true, saved.ready)
            assertNotNull(db.pending().head())
        }
    }
}
