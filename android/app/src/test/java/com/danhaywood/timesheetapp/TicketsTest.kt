package com.danhaywood.timesheetapp

import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

class TicketsTest {
    private val dsp = Client(name = "DSP")
    private val ecp = Client(name = "ECP")
    private val first = Ticket(dsp.id, "WI#001", "First task")
    private val second = Ticket(ecp.id, "PF-001")
    private val day = LocalDate.of(2026, 12, 20)
    private val entry = Allocation(Project.Alpha.copy(client = dsp), 480, 510)

    @Test fun recentClientTicketsIncludeHiddenWorkAndBreakTiesByNumber() {
        val items = (1..13).map { Ticket(dsp.id, "WI#" + it.toString().padStart(2, '0')) }
        val yesterday = day.minusDays(1).toString()
        val other = items.take(10).mapIndexed { index, ticket ->
            ticket.id to usageStamp(yesterday, index * 15)
        }.toMap() + (second.id to usageStamp(day.plusDays(1).toString(), 600))
        val book = TicketBook((items + second).associateBy { it.id }, other)
        val morning = entry.copy(project = entry.project.copy(active = false),
            links = setOf(TicketLink(items[10].id), TicketLink(items[0].id)))
        val hidden = AllocationRow("hidden", "project", day.toString(), 0, 0, "", 900,
            ticketNumbers = items[11].number)
        val timeline = TimelineDay(listOf(morning), initialBook = book, context = DayContext(listOf(hidden)))
        val expected = listOf(items[0], items[10], items[11]) + items.subList(3, 10).reversed()
        assertEquals(expected, book.recentForClient(dsp, day, timeline))
        assertTrue(usageStamp(yesterday, 1425) < hidden.usageStamp())
        assertTrue(hidden.usageStamp() < usageStamp(day.toString(), 0))
        assertEquals(listOf(second), book.recentForClient(ecp, day, timeline))
    }

    @Test fun numericShorthandIsClientScopedAndPreservesCompleteNumbers() {
        val draft = AllocationDraft(entry, listOf(entry))
        val book = TicketBook().updated(listOf(first, Ticket(dsp.id, "001")))
        draft.query = " 001 "
        draft.create(book)
        assertEquals(first.id, draft.value.links.single().ticketId)
        assertTrue(draft.changes(book).isEmpty())
        val directory = TicketDirectory(dsp).apply { creating = true; number = "001" }
        assertNotNull(directory.problem(book))
        directory.number = "002"
        assertEquals("WI#002", directory.newTicket(book)!!.number)
        directory.number = "1".repeat(253)
        assertNull(directory.newTicket(book))
        assertEquals("WI#001", dsp.enteredNumber("wi#001"))
        assertEquals("OTHER-4", dsp.enteredNumber("other-4"))
        assertEquals("001", ecp.enteredNumber("001"))
        assertEquals("ABC-001", dsp.copy(ticketPrefix = " abc- ").normalised().enteredNumber("001"))
        assertEquals("001", dsp.copy(ticketPrefix = " ").normalised().enteredNumber("001"))
    }

    @Test fun identityAndEligibility() {
        assertThrows(IllegalArgumentException::class.java) {
            TicketBook().updated(listOf(first, second.copy(number = first.number)))
        }
        val book = TicketBook().updated(listOf(first, second))
        assertEquals(listOf(first), book.search(dsp.id, " wi#001 "))
        assertEquals(listOf(first), book.search(dsp.id, "TasK"))
        assertTrue(book.search(ecp.id, "task").isEmpty())
        assertTrue(book.search(dsp.id, "WI#1").isEmpty())
        assertTrue(book.search(null, "").isEmpty())
        assertThrows(IllegalArgumentException::class.java) { Ticket(dsp.id, " ") }
        assertThrows(IllegalArgumentException::class.java) { book.updated(listOf(Ticket(dsp.id, "wi#001"))) }
        assertThrows(IllegalArgumentException::class.java) { book.updated(listOf(first.copy(clientId = ecp.id))) }
        assertFalse(book.accepts(entry.copy(links = setOf(TicketLink(second.id)))))
        assertEquals(1, setOf(TicketLink(first.id), TicketLink(first.id)).size)
    }

    @Test fun recentAcrossDaysAndProjectsExcludesUnlinkedAndSelected() {
        val items = (1..6).map { Ticket(dsp.id, "PF-$it") }
        val book = TicketBook(otherUses = mapOf(items[2].id to "2026-12-190600",
            items[3].id to "2026-12-191100", items[4].id to "2026-12-210615",
            second.id to "2026-12-221200")).updated(items + second)
        val used = entry.copy(links = setOf(TicketLink(items[1].id), TicketLink(items[0].id)))
        val target = entry.copy(project = Project.Beta.copy(client = dsp))
        assertEquals(listOf(items[4], items[0], items[1]), book.recent(target, day, listOf(used)))
        assertEquals(listOf(items[4], items[3], items[2]), book.recent(used, day, listOf(used)))
        assertEquals(items, book.search(dsp.id, "pf-"))
    }

    @Test fun expandAndMatchWithinTheClient() {
        val draft = AllocationDraft(entry, listOf(entry))
        draft.query = " straße-001 "
        draft.create(TicketBook())
        val saved = draft.changes(TicketBook()).single()
        assertEquals("STRASSE-001", saved.number)
        val book = TicketBook().updated(listOf(saved))
        assertEquals(listOf(saved), book.search(dsp.id, "straße"))
        assertTrue(book.search(ecp.id, "straße").isEmpty())
        draft.query = "x".repeat(254) + "ß"
        draft.create(book)
        assertEquals(1, draft.value.links.size)
        assertThrows(IllegalArgumentException::class.java) { book.updated(listOf(Ticket(dsp.id, draft.query))) }
        draft.query = "x".repeat(253) + "ß"
        draft.create(book)
        assertEquals(255, draft.changes(book).single().number.length)
    }
}
