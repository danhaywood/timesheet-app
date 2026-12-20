package com.danhaywood.timesheetapp

import androidx.test.platform.app.InstrumentationRegistry
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class TimesheetDatabaseTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val name = "test-${UUID.randomUUID()}.db"
    private val date = LocalDate.of(2028, 2, 29)

    private suspend fun withDatabase(block: suspend (TimesheetDatabase) -> Unit) {
        val db = TimesheetDatabase.open(context, name)
        try {
            block(db)
        } finally {
            db.close()
        }
    }

    private fun databaseTest(test: suspend (TimesheetDatabase) -> Unit) = runBlocking {
        try {
            withDatabase { it.seedLegacy(); test(it) }
        } finally {
            context.deleteDatabase(name)
        }
    }

    @Test fun reopenEveryEditAndKeepNeighbouringDaysSeparate() = databaseTest { db ->
        val store = RoomDayStore(db)
        var day = store.observe(date).first()
        assertEquals(DaySnapshot(date, Project.entries, emptyList()), day)
        suspend fun verify(next: List<Allocation>) {
            store.save(day, next)
            day = day.copy(entries = next)
            withDatabase {
                assertEquals(day, RoomDayStore(it).observe(date).first())
            }
        }
        val a = Allocation(Project.Alpha, 540, 555)
        verify(listOf(a))
        verify(listOf(a.copy(start = 555, end = 570)))
        verify(listOf(a.copy(end = 600)))
        val b = a.copy(end = 600, project = Project.Beta, description = "Review")
        verify(listOf(b))
        val c = Allocation(Project.Admin, 600, 660, "Mail")
        verify(listOf(b, c))
        verify(listOf(b.copy(end = 615), c.copy(start = 615)))
        verify(listOf(b, c))
        val last = Allocation(Project.Gamma, 1425, 1440)
        verify(listOf(b, c, last))
        val tomorrow = store.observe(date.plusDays(1)).first()
        assertTrue(tomorrow.entries.isEmpty())
        assertTrue(runCatching { store.save(tomorrow, listOf(b)) }.isFailure)
        val other = b.copy(id = UUID.randomUUID())
        store.save(tomorrow, listOf(other))
        verify(emptyList())
        assertEquals(listOf(other), store.observe(tomorrow.date).first().entries)
        db.close()
        withDatabase {
            assertEquals(day, RoomDayStore(it).observe(date).first())
        }
    }

    @Test fun rollbackStaleAndDuplicateDelivery() = databaseTest { db ->
        val store = RoomDayStore(db)
        val empty = store.observe(date).first()
        val a = Allocation(Project.Alpha, 540, 600)
        val b = Allocation(Project.Beta, 600, 660)
        val pair = listOf(a, b)
        store.save(empty, pair)
        store.save(empty, pair)
        val baseline = empty.copy(entries = pair)
        assertTrue(runCatching { store.save(empty, listOf(a)) }.isFailure)
        assertTrue(runCatching { store.save(baseline, listOf(a.copy(end = 615), b)) }.isFailure)
        db.openHelper.writableDatabase.execSQL("""
            CREATE TRIGGER reject_second BEFORE UPDATE ON allocations
            WHEN OLD.start = 600 AND EXISTS (SELECT 1 FROM allocations WHERE end = 615)
            BEGIN SELECT RAISE(ABORT, 'second write'); END
        """.trimIndent())
        val moved = listOf(a.copy(end = 615), b.copy(start = 615))
        val error = runCatching { store.save(baseline, moved) }.exceptionOrNull()
        assertTrue(error.toString(), error.toString().contains("second write"))
        assertEquals(baseline, store.observe(date).first())
        db.close()
        withDatabase {
            assertEquals(baseline, RoomDayStore(it).observe(date).first())
        }
    }
}
