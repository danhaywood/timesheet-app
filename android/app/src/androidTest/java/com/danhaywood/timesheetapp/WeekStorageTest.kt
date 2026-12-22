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
        val sample = raw.replaceFirst(""""id":null,"revision":0""",
            """"id":"00000000-0000-0000-0000-000000000099","revision":9007199254740993""")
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
                    for (link in day.links) db.tickets().link(link)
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
            assertEquals(week.days.last().links, db.tickets().links(date.toString()))
            assertNull(db.pending().head())
        }
    }

    @Test fun protectHiddenTimeAndRetainedLinks() = runBlocking {
        val week = fixture()
        seed(week)
        val first = week.days.last().entries.first()
        val extra = LinkRow(UUID.randomUUID().toString(), first.id, week.tickets[1].id)
        open { db ->
            val store = RoomDayStore(db)
            db.timesheet().insert(first.copy(id = UUID.randomUUID().toString(), start = 60, end = 75))
            db.timesheet().insert(first.copy(id = UUID.randomUUID().toString(), start = 285, end = 315))
            db.tickets().link(extra)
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
            val links = json.getJSONArray("links")
            assertEquals(2, links.length())
            for (i in 0 until links.length()) {
                val link = links.getJSONObject(i)
                if (link.getString("id") == extra.id) assertTrue(link.isNull("allocatedSeconds"))
                else {
                    assertEquals(3600L, link.getLong("allocatedSeconds"))
                    assertEquals(1L, link.getJSONObject("base").getLong("revision"))
                }
            }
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
            assertEquals((week.days.last().links + extra).map { it.link() }.toSet(), day.entries.first().links)
            assertEquals(3, day.context.hidden.size)
            assertEquals(week.references.toSet(), day.context.references.values.toSet())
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
            assertEquals(false, saved.ready)
            assertNotNull(db.pending().head())
        }
    }
}
