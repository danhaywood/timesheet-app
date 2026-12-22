package timesheet.shared

import kotlinx.datetime.*
import timesheet.shared.graphql.TypedWeekQuery.*

private fun <T : Any> List<T?>?.rows() = requireNotNull(this).requireNoNulls()

val Project.aliasValues: List<String> get() = aliases.rows().map { it.value }

private val rgb = Regex("#[0-9a-fA-F]{6}")
private val whitespace = Regex("\\s+")

private fun nameKey(value: String): String {
    require(value.isNotBlank() && value.length <= 100)
    return value.trim().replace(whitespace, " ").lowercase()
}

internal fun TypedWeek.validate(start: LocalDate) {
    val ids = mutableSetOf<String>()
    fun register(id: String, revision: Long) {
        require(uuid.matches(id) && ids.add(id) && revision >= 0) { "Invalid record identity or revision" }
    }
    register(owner.id, owner.revision)
    nameKey(owner.name)
    val step = owner.incrementSeconds
    require(step > 0 && (!owner.wholeMinutes || step == 60L))

    val clientsById = clients.rows().associateBy { it.id }
    val projectsById = projects.rows().associateBy { it.id }
    val ticketsById = tickets.rows().associateBy { it.id }
    val clientNames = mutableSetOf<String>()
    for (client in clients.rows()) {
        register(client.id, client.revision)
        require(clientNames.add(nameKey(client.name)))
        require(client.ticketPolicy == "ITEMISED" || client.ticketPolicy == "OPTIONAL")
        client.ticketPrefix?.let { require(it.length in 1..254 && it == it.trim().uppercase()) }
    }
    val codes = mutableSetOf<String>()
    for (project in projects.rows()) {
        register(project.id, project.revision)
        require(project.clientId in clientsById && codes.add(nameKey(project.name)))
        require(project.palettePosition >= 0 && rgb.matches(project.colour))
        val aliases = project.aliasValues
        require(aliases.none { it.isBlank() } && aliases.distinct().size == aliases.size)
    }
    val numbers = mutableSetOf<Pair<String, String>>()
    for (ticket in tickets.rows()) {
        register(ticket.id, ticket.revision)
        require(ticket.clientId in clientsById && numbers.add(ticket.clientId to ticket.number))
        require(ticket.number.length in 1..255 && ticket.number == ticket.number.trim().uppercase())
        require(ticket.description.orEmpty().length <= 2000)
    }

    val dates = days.rows()
    require(dates.size == 7)
    dates.forEachIndexed { index, day ->
        require(day.date == start.plus(index, DateTimeUnit.DAY).toString())
        val entries = day.activities.rows()
        val id = day.id
        if (id == null) require(day.revision == 0L && entries.isEmpty()) else register(id, day.revision)
        var end = 0L
        for (entry in entries.sortedBy { it.startSecond }) {
            register(entry.id, entry.revision)
            val project = requireNotNull(projectsById[entry.projectId])
            val client = clientsById.getValue(project.clientId)
            val duration = entry.durationSeconds
            require(duration > 0 && duration % step == 0L && entry.notes.orEmpty().length <= 2000)
            entry.startSecond?.let {
                require(it in 0..86399 && it >= end && it % step == 0L && duration <= 86400 - it)
                end = it + duration
            }
            val linked = mutableSetOf<String>()
            var remaining = duration
            var complete = true
            for (link in entry.links.rows()) {
                register(link.id, link.revision)
                require(linked.add(link.ticketId) && ticketsById[link.ticketId]?.clientId == client.id)
                val amount = link.allocatedSeconds
                if (amount != null) require(amount > 0 && amount % step == 0L)
                // Incomplete or excessive allocations block export, but the booking is valid.
                if (amount == null || amount > remaining) complete = false else remaining -= amount
            }
            require(entry.ready == (client.ticketPolicy == "OPTIONAL" || (complete && remaining == 0L)))
        }
    }
}
