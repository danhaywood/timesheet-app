package com.danhaywood.timesheetapp

import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

class TicketsTest {
    private val dsp = Client(name = "DSP")
    private val ecp = Client(name = "ECP")
    private val first = Ticket(dsp.id, "WI#001", "First task")
    private val second = Ticket(ecp.id, first.number)
    private val day = LocalDate.of(2026, 12, 20)
    private val entry = Allocation(Project.Alpha.copy(client = dsp), 480, 510)

    @Test fun identityAndEligibility() {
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
        assertFalse(book.accepts(entry.copy(links = setOf(TicketLink(first.id), TicketLink(first.id)))))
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
}
