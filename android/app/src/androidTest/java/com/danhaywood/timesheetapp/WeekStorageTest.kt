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
}
