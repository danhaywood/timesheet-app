package com.danhaywood.timesheetapp

import java.time.LocalDate
import java.util.UUID

internal fun String.ticketNumber() = trim().uppercase(java.util.Locale.ROOT)

internal data class Ticket(
    val clientId: UUID,
    val number: String,
    val title: String = "",
    val description: String = "",
    val id: UUID = UUID.randomUUID(),
    val nullTitle: Boolean = false,
    val nullDescription: Boolean = false
) {
    init { require(number.isNotBlank() && number == number.trim()) }
    val key get() = number.ticketNumber().lowercase()

    fun canonical(): Ticket = copy(number = number.ticketKey()).also { require(it.number.length <= 255) }
}

// Fixed-width local times sort chronologically, with unscheduled work below midnight.
internal fun usageStamp(date: String, minute: Int?) =
    date + (minute?.toString()?.padStart(4, '0') ?: "----")

internal data class TicketLink(val ticketId: UUID)

// Keep the displayed day out of the stored ranking so that Undo can expose an earlier use.
internal data class TicketBook(
    val tickets: Map<UUID, Ticket> = emptyMap(),
    val otherUses: Map<UUID, String> = emptyMap(),
) {
    fun search(clientId: UUID?, query: String): List<Ticket> {
        val term = query.ticketNumber().lowercase()
        return tickets.values.filter {
            it.clientId == clientId && (term in it.key || query.trim().lowercase() in it.title.lowercase())
        }.sortedBy { it.key }
    }

    fun recent(draft: Allocation, date: LocalDate, entries: List<Allocation>): List<Ticket> =
        ranked(draft.project.client?.id, date, entries, emptyList(), draft.links.map { it.ticketId }.toSet()).take(3)

    fun recentForClient(client: Client, date: LocalDate, day: TimelineDay): List<Ticket> =
        ranked(client.id, date, day.entries, day.context.hidden, emptySet()).take(10)

    private fun ranked(clientId: UUID?, date: LocalDate, entries: List<Allocation>,
        hidden: List<AllocationRow>, excluded: Set<UUID>): List<Ticket> {
        val last = otherUses.toMutableMap()
        for (entry in entries) {
            val stamp = usageStamp(date.toString(), entry.start)
            for (link in entry.links) last.merge(link.ticketId, stamp, ::maxOf)
        }
        if (hidden.isNotEmpty()) {
            val byNumber = tickets.values.associateBy { it.number }
            for (row in hidden) for (number in row.ticketNumbers.readNumbers()) {
                last.merge(byNumber.getValue(number).id, row.usageStamp(), ::maxOf)
            }
        }
        return tickets.values.filter {
            it.clientId == clientId && it.id in last && it.id !in excluded
        }.sortedWith(compareByDescending<Ticket> { last[it.id] }.thenBy { it.number })
    }

    fun updated(changes: Collection<Ticket>): TicketBook {
        if (changes.isEmpty()) return this
        val next = tickets.toMutableMap()
        for (draft in changes) {
            val ticket = draft.canonical()
            val old = next.put(ticket.id, ticket)
            require(old == null || (old.clientId == ticket.clientId && old.number == ticket.number))
        }
        require(next.values.distinctBy { it.number }.size == next.size)
        return copy(tickets = next)
    }

    fun accepts(entry: Allocation): Boolean =
        entry.links.distinctBy { it.ticketId }.size == entry.links.size &&
            entry.links.all { link ->
                val ticket = tickets[link.ticketId]
                ticket != null && ticket.clientId == entry.project.client?.id
            }
}
