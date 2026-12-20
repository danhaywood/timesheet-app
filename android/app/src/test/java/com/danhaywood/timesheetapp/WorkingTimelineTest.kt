package com.danhaywood.timesheetapp

import java.time.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.flow
import org.junit.Assert.*
import org.junit.Test

class WorkingTimelineTest {
    private var clock = Clock.fixed(Instant.parse("2027-01-01T00:30:00Z"), ZoneOffset.UTC)
    private val initial = LocalDate.now(clock)
    private val rows = mutableMapOf<LocalDate, List<Allocation>>()
    private val last = Allocation(Project.Gamma, 1425, 1440)
    private var failRead = false
    private var failWrite = false
    private var lostAck = false
    private var gate: CompletableDeferred<Unit>? = null
    private var delayed: LocalDate? = null
    private var writes = 0
    private val store = object : DayStore {
        override fun observe(date: LocalDate) = flow {
            if (date == delayed) gate!!.await()
            check(!failRead)
            emit(DaySnapshot(date, Project.entries, rows[date].orEmpty()))
        }

        override suspend fun save(before: DaySnapshot, next: List<Allocation>) {
            writes++
            gate?.await()
            check(!failWrite && rows[before.date].orEmpty() == before.entries)
            rows[before.date] = next
            check(!lostAck)
        }
    }
    private fun session() = WorkingTimeline(store, CoroutineScope(Dispatchers.Unconfined)) { clock }
        .apply { start() }
    private val screen = session()
    private val day get() = screen.day!!

    @Test fun calendarTravelAndHistory() {
        val original = day
        day.save(last)
        screen.stop()
        clock = clock.withZone(ZoneId.of("America/New_York"))
        screen.start()
        assertEquals(initial, screen.date)
        assertEquals(LocalDate.of(2026, 12, 31), screen.today)
        screen.select(initial)
        assertTrue(day.canUndo)
        screen.select(screen.today)
        assertTrue(day.entries.isEmpty())
        assertFalse(day.canUndo)
        original.undo()
        day.save(last.copy(id = java.util.UUID.randomUUID()))
        screen.select(screen.date.plusDays(1))
        assertEquals(listOf(last), day.entries)
        assertFalse(day.canUndo)
        clock = Clock.fixed(Instant.parse("2027-03-28T00:30:00Z"), ZoneId.of("Europe/London"))
        screen.refreshToday()
        screen.select(screen.today)
        day.save(last.copy(id = java.util.UUID.randomUUID()))
        clock = Clock.offset(clock, Duration.ofHours(23))
        screen.refreshToday()
        assertEquals(screen.date.plusDays(1), screen.today)
        assertEquals("23:45–24:00", day.entries.single().timeRange)
        assertEquals(screen.today, session().date)
    }

    @Test fun readFailureRapidNavigationAndInvalidEdits() {
        failRead = true
        screen.select(initial.plusDays(1))
        assertNull(screen.day)
        assertFalse(screen.editable)
        failRead = false
        screen.retry()
        assertTrue(screen.editable)
        delayed = initial
        gate = CompletableDeferred()
        screen.select(initial)
        assertNull(screen.day)
        val leap = LocalDate.of(2028, 2, 29)
        rows[leap] = listOf(last)
        screen.select(leap)
        gate!!.complete(Unit)
        assertEquals(listOf(last), day.entries)
        assertNotNull(day.save(last.copy(start = 1426)))
        assertNotNull(day.save(last.copy(end = 1455)))
        assertNotNull(day.save(Allocation(Project.Admin, 1410, 1440)))
        assertEquals(0, writes)
    }

    @Test fun serialWritesFailedUndoAndDiscard() {
        gate = CompletableDeferred()
        day.save(last)
        day.save(last.copy(start = 1410))
        screen.select(initial.minusDays(1))
        assertEquals(initial, screen.date)
        assertEquals(1, writes)
        assertTrue(day.entries.isEmpty())
        gate!!.complete(Unit)
        failWrite = true
        day.undo()
        assertEquals(StorageStatus.SaveFailed, screen.status)
        screen.select(initial.plusDays(1))
        assertEquals(initial, screen.date)
        assertTrue(day.canUndo)
        screen.discard()
        assertTrue(day.canUndo)
        day.undo()
        failWrite = false
        screen.retry()
        assertFalse(day.canUndo)
        assertTrue(rows.getValue(initial).isEmpty())
    }

    @Test fun retainEditorUntilAcknowledgedOrDiscarded() {
        day.save(last)
        val draft = AllocationDraft(last, day.entries)
        day.editor = draft
        draft.change(last.copy(start = 1410, description = "Draft"))
        failWrite = true
        day.save(draft.value)
        assertSame(draft, day.editor)
        assertEquals(listOf(last), day.entries)
        screen.retry()
        screen.discard()
        assertNull(day.editor)
        day.editor = draft
        day.delete(last)
        assertSame(draft, day.editor)
        assertTrue(day.canUndo)
        failWrite = false
        screen.retry()
        assertNull(day.editor)
        assertTrue(day.deleted)
        day.undo()
        assertEquals(listOf(last), day.entries)
        day.undo()
        assertFalse(day.canUndo)
    }

    @Test fun staleEditorCannotReplaceNewNeighbour() {
        day.save(last)
        day.editor = AllocationDraft(last, day.entries)
        val neighbour = Allocation(Project.Alpha, 1410, 1425)
        rows[initial] = listOf(neighbour, last)
        day.save(last.copy(start = 1410, description = "Stale"))
        assertEquals(rows[initial], day.entries)
        assertTrue(screen.editorConflict)
        assertNull(day.editor)
        assertFalse(day.canUndo)
    }

    @Test fun uncertainUndoConsumesOnlyOneStep() {
        day.save(last)
        day.save(last.copy(description = "Edited"))
        lostAck = true
        failRead = true
        day.undo()
        day.undo()
        assertEquals(3, writes)
        assertEquals(StorageStatus.ReadFailed, screen.status)
        failRead = false
        screen.retry()
        assertEquals(listOf(last), day.entries)
        assertTrue(day.canUndo)
        day.undo()
        assertFalse(day.canUndo)
        assertTrue(rows.getValue(initial).isEmpty())
        assertEquals(4, writes)
    }

    @Test fun uncertainOutcomeRetryAndStaleBaseline() {
        failWrite = true
        day.save(last)
        failWrite = false
        lostAck = true
        failRead = true
        screen.retry()
        assertEquals(StorageStatus.ReadFailed, screen.status)
        assertFalse(screen.canNavigate)
        failRead = false
        screen.retry()
        assertEquals(listOf(last), day.entries)
        assertTrue(day.canUndo)
        assertEquals(2, writes)
        val newer = last.copy(description = "Elsewhere")
        rows[initial] = listOf(newer)
        day.delete(last)
        assertEquals(StorageStatus.Refreshed, screen.status)
        assertEquals(listOf(newer), day.entries)
        assertFalse(day.canUndo)
    }
}
