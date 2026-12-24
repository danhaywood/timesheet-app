package com.danhaywood.timesheetapp

import java.util.UUID
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlin.math.roundToInt

/** Bounds belong to the original edit, even after the draft moves. */
internal class AllocationDraft(val original: Allocation, entries: List<Allocation>) {
    val lower = entries.filter { it.end <= original.start }.maxOfOrNull { it.end }
        ?: maxOf(GridHours.start, original.start - 120)
    val upper = entries.filter { it.start >= original.end }.minOfOrNull { it.start }
        ?: minOf(GridHours.end, original.end + 120)
    val slots = (upper - lower) / GridHours.interval
    var value by mutableStateOf(original)
        private set
    var problem by mutableStateOf<String?>(null)
    var ticketWarning by mutableStateOf<String?>(null)
        private set

    private var staged by mutableStateOf(emptyMap<UUID, Ticket>())
    var review by mutableStateOf(emptyMap<UUID, Ticket>())
        private set
    var query by mutableStateOf("")
    var searching by mutableStateOf(false)
    var details by mutableStateOf<Ticket?>(null)

    fun protectedTickets(): Set<UUID> = buildSet {
        value.links.mapTo(this) { it.ticketId }
        addAll(staged.keys)
        addAll(review.keys)
        details?.let { add(it.id) }
    }

    fun selected(book: TicketBook) = value.links.map { staged[it.ticketId] ?: book.tickets.getValue(it.ticketId) }

    fun changes(book: TicketBook) = selected(book).filter { book.tickets[it.id] != it }

    fun attach(ticket: Ticket) {
        if (value.project.client?.id != ticket.clientId || value.links.any { it.ticketId == ticket.id }) return
        val link = original.links.find { it.ticketId == ticket.id } ?: TicketLink(ticket.id)
        change(value.copy(links = value.links + link))
        query = ""
    }

    fun create(book: TicketBook) {
        val client = value.project.client ?: return
        val number = client.enteredNumber(query)
        if (number.isEmpty() || number.length > 255 || ',' in number) return
        val existing = (book.tickets.values + staged.values).find {
            it.key == number.lowercase()
        }
        val ticket = existing ?: Ticket(client.id, number).also { stage(it) }
        attach(ticket)
    }

    fun stage(ticket: Ticket) {
        staged = staged + (ticket.id to ticket)
        finishReview(ticket.id)
    }

    fun finishReview(id: UUID) {
        review = review - id
        problem = null
        ticketWarning = null
        details = null
    }

    fun detach(ticket: Ticket) {
        review = review - ticket.id
        staged = staged - ticket.id
        change(value.copy(links = value.links.filterNot { it.ticketId == ticket.id }.toSet()))
    }

    fun change(next: Allocation) {
        if (next.project.client?.id != value.project.client?.id) query = ""
        value = next
        problem = null
        ticketWarning = null
    }

    fun adjust(start: Boolean, minute: Float) {
        val step = GridHours.interval
        val snapped = (minute / step).roundToInt() * step
        change(if (start) value.copy(start = snapped.coerceIn(lower, value.end - step))
            else value.copy(end = snapped.coerceIn(value.start + step, upper)))
    }

    fun rebind(projects: List<Project>, entries: List<Allocation>, old: TicketBook, book: TicketBook): AllocationDraft {
        val current = entries.single { it.id == original.id }
        return AllocationDraft(current, entries).also { draft ->
            draft.change(value.copy(project = projects.single { it.id == value.project.id }))
            draft.staged = staged
            draft.review = review
            draft.query = query
            draft.searching = searching
            draft.details = details?.takeIf { it.clientId == draft.value.project.client?.id }
            // A competing save may have created the same number under another UUID.
            for (ticket in staged.values + listOfNotNull(details)) {
                val existing = book.tickets.values.find { it.clientId == ticket.clientId && it.key == ticket.key }
                    ?: continue
                if (existing == old.tickets[ticket.id] || existing == ticket) continue
                draft.staged = draft.staged - ticket.id
                draft.value = draft.value.copy(links = draft.value.links.map {
                    if (it.ticketId == ticket.id) it.copy(ticketId = existing.id) else it
                }.toSet())
                if (details?.id == ticket.id) draft.details = null
                val local = existing.copy(title = ticket.title, description = ticket.description,
                    nullTitle = ticket.nullTitle, nullDescription = ticket.nullDescription)
                if (local != existing && (ticket.id in old.tickets || ticket.title.isNotEmpty() ||
                        ticket.description.isNotEmpty())) {
                    draft.review = draft.review + (existing.id to local)
                }
                draft.ticketWarning = "Ticket ${ticket.number} changed. Review the saved details before saving."
            }
        }
    }
}
