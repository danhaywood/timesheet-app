package com.danhaywood.timesheetapp

import androidx.test.platform.app.InstrumentationRegistry
import java.time.LocalDate
import java.time.YearMonth
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Test

class TicketStorageTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val name = "tickets-${UUID.randomUUID()}.db"
    private var db = TimesheetDatabase.open(context, name)
    private var store = RoomDayStore(db)
    private val date = LocalDate.of(2026, 12, 20)
    private suspend fun read() = store.observe(date).first()
    private suspend fun totals() = MonthlyTotals(store.totals(YearMonth.from(date)).first())

    @After fun cleanup() {
        db.close()
        context.deleteDatabase(name)
    }

    @Test fun standaloneTicketsCheckReferencesAndIdentityAtCommit() = runBlocking {
        val initial = read()
        val dsp = initial.projects.first()
        val other = initial.projects[1]
        val ecp = initial.projects.first { it.client?.name == "ECP" }
        val ticket = Ticket(dsp.client!!.id, "WI#001", "Review")
        val independent = Ticket(ecp.client!!.id, "WI#0012")
        suspend fun change(item: Ticket, remove: Boolean = false, ids: Set<UUID> = emptySet()) =
            store.changeTicket(dsp.client!!, item, remove, ids)
        change(ticket)
        change(ticket)
        assertTrue(runCatching { change(ticket.copy(id = UUID.randomUUID(), number = "wi#001")) }.isFailure)
        assertTrue(runCatching { change(independent) }.isFailure)
        assertTrue(runCatching { store.changeTicket(ecp.client!!, independent.copy(number = ticket.number), false, emptySet()) }.isFailure)
        store.changeTicket(ecp.client!!, independent, false, emptySet())
        assertTrue(runCatching { change(ticket, true, setOf(ticket.id)) }.isFailure)
        assertTrue(runCatching { change(ticket.copy(title = "stale"), true) }.isFailure)
        val entry = Allocation(other, 540, 600, links = setOf(TicketLink(ticket.id)))
        store.save(read(), listOf(entry))
        store.saveProject(other, other.copy(active = false))
        assertTrue(runCatching { change(ticket, true) }.isFailure)
        val shorter = Ticket(dsp.client!!.id, "WI#00")
        change(shorter)
        change(shorter, true)
        assertEquals(60, totals().recordedMinutes)
        val tomorrow = store.observe(date.plusDays(1)).first()
        assertTrue(ticket.id in tomorrow.book.otherUses)
        store.save(read(), emptyList())
        change(ticket, true)
        db.close()
        db = TimesheetDatabase.open(context, name)
        store = RoomDayStore(db)
        assertEquals(listOf(independent), read().book.tickets.values.toList())
    }

    @Test fun incompleteBreakdownAndTotalsSurviveRestartAndRestore() = runBlocking {
        val before = read()
        val dsp = before.projects.first()
        val tickets = (1..3).map { Ticket(dsp.client!!.id, "WI#000$it") }
        val entry = Allocation(dsp, 540, 570, links = tickets.map { TicketLink(it.id) }.toSet())
        val ecp = Allocation(before.projects.first { it.name == "BA_CM (ADM)" }, 570, 600)
        val home = Allocation(before.projects.last(), 600, 615)
        val next = listOf(entry, ecp, home)
        store.saveWithTickets(before, next, tickets)
        store.saveWithTickets(before, next, tickets)
        db.close()
        db = TimesheetDatabase.open(context, name)
        store = RoomDayStore(db)
        assertEquals(next, read().entries)
        assertEquals(75, totals().recordedMinutes)
        assertEquals(60, totals().clientMinutes)
        assertEquals(30, totals().clients.single { it.name == "DSP" }.minutes)
        val other = store.observe(date.plusDays(1)).first()
        assertEquals(tickets, other.book.recent(Allocation(other.projects[1], 540, 555), other.date, other.entries))
        assertTrue(runCatching { store.saveProject(dsp, dsp.copy(client = home.project.client)) }.isFailure)
        assertTrue(runCatching { store.save(read(), listOf(entry.copy(project = ecp.project))) }.isFailure)
        store.save(read(), listOf(entry.copy(end = 555, links = emptySet()), ecp, home))
        assertEquals(45, totals().clientMinutes)
        store.restore(read(), next)
        assertEquals(next, read().entries)
        assertEquals(60, totals().clientMinutes)
        store.save(read(), emptyList())
        assertEquals(3, read().book.tickets.size)
        assertTrue(db.timesheet().entries(date.toString()).isEmpty())
        for (project in before.projects.filter { it.client == dsp.client }) {
            assertTrue(runCatching { store.saveProject(project, project.copy(client = home.project.client)) }.isFailure)
        }
        assertTrue(runCatching { store.removeClient(dsp.client!!) }.isFailure)
        assertTrue(dsp.client in read().clients)
    }

    @Test fun failedLinkInsertRollsBackTicketAndActivity() = runBlocking {
        val before = read()
        val project = before.projects.first()
        val ticket = Ticket(project.client!!.id, "PF-123")
        val linked = listOf(Allocation(project, 540, 600, links = setOf(TicketLink(ticket.id))))
        val sql = db.openHelper.writableDatabase
        sql.execSQL("""CREATE TRIGGER fail_link BEFORE INSERT ON allocations
            BEGIN SELECT RAISE(ABORT, 'rollback'); END""")
        assertTrue(runCatching { store.saveWithTickets(before, linked, listOf(ticket)) }.isFailure)
        assertEquals(before, read())
        sql.execSQL("DROP TRIGGER fail_link")
        store.saveWithTickets(before, linked, listOf(ticket))
        assertEquals(linked, read().entries)
        val duplicate = Ticket(ticket.clientId, "pf-123")
        val stale = listOf(linked.single().copy(links = setOf(TicketLink(duplicate.id))))
        assertTrue(runCatching { store.saveWithTickets(before, stale, listOf(duplicate)) }.isFailure)
        assertEquals(listOf(ticket), read().book.tickets.values.toList())
    }
}
