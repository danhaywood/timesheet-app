package com.danhaywood.timesheetapp

import androidx.test.platform.app.InstrumentationRegistry
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Test

class PendingStorageTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val name = "pending-${UUID.randomUUID()}.db"
    private var db = TimesheetDatabase.open(context, name)
    private val store get() = RoomDayStore(db)
    private val queue get() = db.pending()
    private val date = LocalDate.of(2026, 12, 20)
    private suspend fun read(offset: Long = 0) = store.observe(date.plusDays(offset)).first()
    private suspend fun count(n: Int) = assertEquals(n, queue.count().first())
    private suspend fun accept() = assertEquals(1, queue.acknowledge(queue.dispatch()!!.operation))

    @After fun cleanup() {
        db.close()
        context.deleteDatabase(name)
    }

    @Test fun boundaryAndDeletionSurviveRestartAndDuplicateDelivery() = runBlocking {
        val day = read()
        count(0)
        val a = Allocation(day.projects.first(), 540, 600)
        val b = Allocation(day.projects.last(), 600, 660)
        store.save(day, listOf(a, b))
        store.save(read(1), listOf(a.copy(id = UUID.randomUUID())))
        accept()
        accept()
        val before = read()
        val moved = listOf(a.copy(end = 615), b.copy(start = 615))
        store.save(before, moved)
        store.save(before, moved)
        store.save(read(1), emptyList())
        val sent = queue.dispatch()!!
        assertEquals(2, sent.edit().targets.size)
        db.close()
        db = TimesheetDatabase.open(context, name)
        count(2)
        assertEquals(sent, queue.dispatch())
        assertEquals(0, queue.acknowledge("unmatched"))
        accept()
        val deletion = queue.dispatch()!!
        assertTrue(deletion.edit().after.isEmpty())
        assertTrue(deletion.original.contains("2026-12-21"))
        assertEquals(0, queue.acknowledge(sent.operation))
        assertEquals(1, queue.conflict(deletion.operation))
        assertNull(queue.dispatch())
        assertEquals(0, queue.acknowledge(deletion.operation))
        count(1)
        queue.keepLocal(deletion.operation)
        assertNotEquals(deletion.operation, queue.dispatch()!!.operation)
        accept()
        count(0)
    }

    @Test fun rollbackAndRestoreAcrossDispatch() = runBlocking {
        val day = read()
        val a = Allocation(day.projects.first(), 540, 600)
        db.openHelper.writableDatabase.execSQL(
            "CREATE TRIGGER fail BEFORE INSERT ON pending_edits BEGIN SELECT RAISE(ABORT,'fail'); END")
        assertTrue(runCatching { store.save(day, listOf(a)) }.isFailure)
        assertEquals(day, read())
        count(0)
        db.openHelper.writableDatabase.execSQL("DROP TRIGGER fail")
        store.save(day, listOf(a))
        store.restore(read(), emptyList())
        count(0)
        store.restore(read(), listOf(a))
        val frozen = queue.dispatch()!!
        store.restore(read(), emptyList())
        count(2)
        assertEquals(frozen, queue.dispatch())
        accept()
        assertEquals(frozen.edit().after, queue.head()!!.edit().before)
        store.restore(read(), listOf(a))
        count(0)
    }

    @Test fun undoCreationBehindRetainedTicketThenRedo() = runBlocking {
        val project = read().projects.first()
        val entry = Allocation(project, 540, 600)
        val ticket = Ticket(project.client!!.id, "WI#123")
        val edited = entry.copy(description = "Review")
        val tagged = edited.copy(links = setOf(TicketLink(ticket.id)))
        store.save(read(), listOf(entry))
        store.save(read(), listOf(edited))
        store.saveWithTickets(read(), listOf(tagged), listOf(ticket))
        count(2)
        store.restore(read(), listOf(edited))
        store.restore(read(), listOf(entry))
        count(2)
        store.restore(read(), emptyList())
        count(1)
        val retained = queue.head()!!
        assertEquals(ticket.snapshot(), retained.edit().after)
        assertEquals(ticket, read().book.tickets[ticket.id])
        store.restore(read(), listOf(entry))
        store.restore(read(), listOf(edited))
        store.restore(read(), listOf(tagged))
        count(2)
        assertEquals(retained, queue.head())
        store.restore(read(), listOf(edited))
        store.restore(read(), listOf(entry))
        store.restore(read(), emptyList())
        count(1)
        store.changeTicket(project.client!!, ticket, true, emptySet())
        count(0)
    }

    @Test fun undoCannotCancelDispatchedCreationBehindRetainedTicket() = runBlocking {
        val project = read().projects.first()
        val entry = Allocation(project, 540, 600)
        val ticket = Ticket(project.client!!.id, "WI#456")
        store.save(read(), listOf(entry))
        val sent = queue.dispatch()!!
        store.saveWithTickets(read(), listOf(entry.copy(links = setOf(TicketLink(ticket.id)))), listOf(ticket))
        store.restore(read(), listOf(entry))
        store.restore(read(), emptyList())
        count(3)
        assertEquals(sent, queue.dispatch())
        accept()
        assertEquals(ticket.snapshot(), queue.head()!!.edit().after)
        accept()
        assertEquals(sent.edit().after, queue.head()!!.edit().before)
    }

    @Test fun catalogueAndTaggedDay() = runBlocking {
        val client = Client(name = "Local")
        store.saveClient(null, client)
        val project = Project(UUID.randomUUID(), "LOCAL", -123, client = client, description = "Notes")
        store.saveProject(null, project)
        store.saveProject(null, project)
        val ticket = Ticket(client.id, "ONE")
        store.changeTicket(project.client!!, ticket, false, emptySet())
        count(3)
        assertEquals(client.snapshot(), queue.head()!!.edit().after)
        accept()
        val position = db.projects().projects().single { it.id == project.id.toString() }.position
        assertEquals(project.snapshot(position), queue.head()!!.edit().after)
        accept()
        assertEquals(ticket.snapshot(), queue.head()!!.edit().after)
        accept()
        store.changeTicket(project.client!!, ticket, true, emptySet())
        assertEquals(ticket.snapshot(), queue.head()!!.edit().before)
        accept()
        val tag = Ticket(client.id, "TWO")
        val entry = Allocation(project, 540, 600, links = setOf(TicketLink(tag.id)))
        store.saveWithTickets(read(), listOf(entry), listOf(tag))
        count(1)
        assertEquals(dayRecords(date.toString(), listOf(entry), listOf(tag)), queue.head()!!.edit().after)
        val grouped = queue.head()
        store.restore(read(), emptyList())
        assertEquals(tag.snapshot(), queue.head()!!.edit().after)
        store.restore(read(), listOf(entry))
        count(1)
        assertEquals(grouped, queue.head())
        store.restore(read(), emptyList())
        val retained = queue.dispatch()!!
        store.restore(read(), listOf(entry))
        count(2)
        assertEquals(retained, queue.dispatch())
    }
}
