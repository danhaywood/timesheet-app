package com.danhaywood.timesheetapp

import java.time.LocalDate
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.flow
import org.junit.Assert.*
import org.junit.Test

class TicketHistoryTest {
    private val project = Project.Alpha.copy(client = Client(name = "DSP"))
    private val entry = Allocation(project, 540, 570)
    private val ticket = Ticket(project.client!!.id, "WI#0123")
    private val tagged = entry.copy(links = setOf(TicketLink(ticket.id)))
    private val day = TimelineDay(listOf(entry), listOf(project))

    @Test fun protectDraftAndAllHistoryWithoutLosingRedo() {
        day.save(tagged, listOf(ticket))
        day.undo()
        assertNotNull(day.deletionProblem(ticket))
        day.redo()
        day.save(entry)
        day.save(entry.copy(description = "More work"))
        assertNotNull(day.deletionProblem(ticket))
        val clean = TimelineDay(listOf(entry), listOf(project), initialBook = day.book)
        assertNull(clean.deletionProblem(ticket))
        clean.editor = AllocationDraft(entry, clean.entries).also { it.attach(ticket) }
        assertNotNull(clean.deletionProblem(ticket))
    }

    @Test fun sharedDetailsAreIndependentOfHistoryAndLastLink() {
        day.save(tagged, listOf(ticket))
        day.delete(tagged)
        day.undo()
        val latest = ticket.copy(title = "Review")
        day.save(tagged, listOf(latest))
        assertTrue(day.canRedo)
        day.undo()
        assertEquals(listOf(entry), day.entries)
        assertFalse(day.canUndo)
        day.redo()
        assertEquals(tagged.links, day.entries.single().links)
        assertEquals(latest, day.book.tickets[ticket.id])
        day.redo()
        assertTrue(day.entries.isEmpty())
        day.undo()
        day.save(entry)
        assertEquals(latest, day.book.tickets[ticket.id])
    }

    @Test fun switchClientsAndCancelNewTickets() {
        val draft = AllocationDraft(entry, day.entries)
        draft.query = " WI#0123 "
        draft.create(day.book)
        draft.query = "wi#0123"
        draft.create(day.book)
        val pending = draft.selected(day.book).single()
        draft.change(draft.value.copy(project = project.copy(client = Client(name = "HAL"))))
        assertFalse(day.book.updated(draft.changes(day.book)).accepts(draft.value))
        draft.detach(pending)
        assertTrue(draft.changes(day.book).isEmpty())
        assertTrue(day.book.tickets.isEmpty())
    }

    @Test fun competingCreationReusesSavedIdentityAndPreservesActivityDraft() {
        val draft = AllocationDraft(entry, listOf(entry))
        draft.change(entry.copy(description = "Keep"))
        draft.query = "wi#0123"
        draft.create(day.book)
        draft.stage(draft.selected(day.book).single().copy(title = "Local", description = "Pending"))
        val book = day.book.updated(listOf(ticket))
        val refreshed = draft.rebind(listOf(project), day.entries, day.book, book)
        assertEquals("Keep", refreshed.value.description)
        assertEquals(ticket, refreshed.selected(book).single())
        assertTrue(refreshed.changes(book).isEmpty())
        assertNotNull(refreshed.ticketWarning)
        val local = ticket.copy(title = "Local", description = "Pending")
        assertEquals(local, refreshed.review[ticket.id])
        refreshed.stage(local)
        assertTrue(refreshed.review.isEmpty())
        assertEquals(listOf(local), refreshed.changes(book))
    }

    @Test fun rollbackRetryLostAcknowledgementAndDiscard() {
        var saved = DaySnapshot(LocalDate.now(), listOf(project), listOf(entry))
        var fail = true
        val store = object : DayStore {
            override fun observe(date: LocalDate) = flow { emit(saved.copy(date = date)) }
            override suspend fun save(before: DaySnapshot, next: List<Allocation>) {
                saved = before.copy(entries = next)
            }
            override suspend fun saveWithTickets(before: DaySnapshot, next: List<Allocation>, changes: List<Ticket>) {
                check(!fail)
                val latest = before.book.updated(changes).copy(
                    otherUses = mapOf(ticket.id to "2026-12-191100"))
                saved = before.copy(entries = next, book = latest)
                error("Lost acknowledgement")
            }
        }
        val screen = WorkingTimeline(store, CoroutineScope(Dispatchers.Unconfined)).apply { start() }
        val working = screen.day!!
        working.editor = AllocationDraft(entry, working.entries)
        working.save(tagged, listOf(ticket))
        assertFalse(working.canUndo)
        assertNotNull(working.editor)
        screen.discard()
        assertTrue(working.book.tickets.isEmpty())
        working.save(tagged, listOf(ticket))
        fail = false
        screen.retry()
        assertEquals(tagged, working.entries.single())
        assertEquals(ticket, saved.book.tickets[ticket.id])
        assertTrue(screen.day!!.canUndo)
        screen.day!!.undo()
        assertFalse(screen.day!!.canUndo)
        assertEquals(entry, saved.entries.single())
    }
}
