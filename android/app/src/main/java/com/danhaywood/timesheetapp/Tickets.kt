package com.danhaywood.timesheetapp

import java.time.LocalDate
import java.util.UUID

internal data class Ticket(
    val clientId: UUID,
    val number: String,
    val title: String = "",
    val description: String = "",
    val id: UUID = UUID.randomUUID()
) {
    init { require(number.isNotBlank() && number == number.trim()) }
    val key get() = number.lowercase()
}

internal data class TicketLink(val ticketId: UUID, val id: UUID = UUID.randomUUID())

// Keep the displayed day out of the stored ranking so that Undo can expose an earlier use.
internal data class TicketBook(
    val tickets: Map<UUID, Ticket> = emptyMap(),
    val otherUses: Map<UUID, String> = emptyMap(),
    val otherTaggedProjects: Set<UUID> = emptySet()
) {
    fun search(clientId: UUID?, query: String): List<Ticket> {
        val term = query.trim().lowercase()
        return tickets.values.filter {
            it.clientId == clientId && (term in it.key || term in it.title.lowercase())
        }.sortedBy { it.key }
    }

    fun recent(draft: Allocation, date: LocalDate, entries: List<Allocation>): List<Ticket> {
        val last = otherUses.toMutableMap()
        for (entry in entries) {
            val stamp = date.toString() + entry.start.toString().padStart(4, '0')
            for (link in entry.links) last.merge(link.ticketId, stamp, ::maxOf)
        }
        val selected = draft.links.map { it.ticketId }.toSet()
        return tickets.values.filter {
            it.clientId == draft.project.client?.id && it.id in last && it.id !in selected
        }.sortedWith(compareByDescending<Ticket> { last[it.id] }.thenBy { it.key }).take(3)
    }

    fun updated(changes: Collection<Ticket>): TicketBook {
        if (changes.isEmpty()) return this
        val next = tickets.toMutableMap()
        for (ticket in changes) {
            val old = next.put(ticket.id, ticket)
            require(old == null || (old.clientId == ticket.clientId && old.number == ticket.number))
        }
        require(next.values.distinctBy { it.clientId to it.key }.size == next.size)
        return copy(tickets = next)
    }

    fun accepts(entry: Allocation): Boolean =
        entry.links.distinctBy { it.ticketId }.size == entry.links.size &&
            entry.links.all { link ->
                val ticket = tickets[link.ticketId]
                ticket != null && ticket.clientId == entry.project.client?.id
            }
}
