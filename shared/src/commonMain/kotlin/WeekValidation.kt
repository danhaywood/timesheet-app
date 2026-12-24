package timesheet.shared

import kotlinx.datetime.*
import timesheet.shared.graphql.TypedWeekQuery.*

private fun <T : Any> List<T?>?.rows() = requireNotNull(this).requireNoNulls()

val Activity.numbers: List<String> get() = ticketNumbers.rows().map { it.value }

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

    val clientsById = clients.rows().associateBy { it.clientCode }
    val projectsById = projects.rows().associateBy { it.projectCode }
    val ticketsById = tickets.rows().associateBy { it.ticketNumber }
    fun checkCode(code: String, revision: Long) {
        require(revision >= 0 && code.length in 1..100 && code == code.trim().replace(whitespace, " ").uppercase())
    }
    require(clientsById.size == clients.rows().size && projectsById.size == projects.rows().size &&
        ticketsById.size == tickets.rows().size)
    val clientNames = mutableSetOf<String>()
    for (client in clients.rows()) {
        checkCode(client.clientCode, client.revision)
        require(clientNames.add(nameKey(client.name)))
        require(client.ticketPolicy == "ITEMISED" || client.ticketPolicy == "OPTIONAL")
        client.ticketPrefix?.let { require(it.length in 1..254 && it == it.trim().uppercase()) }
    }
    val codes = mutableSetOf<String>()
    for (project in projects.rows()) {
        checkCode(project.projectCode, project.revision)
        require(project.clientCode in clientsById && codes.add(nameKey(project.name)))
        require(project.palettePosition >= 0 && rgb.matches(project.colour))
        val aliases = project.aliasValues
        require(aliases.none { it.isBlank() } && aliases.distinct().size == aliases.size)
    }
    for (ticket in tickets.rows()) {
        require(ticket.revision >= 0 && ',' !in ticket.ticketNumber)
        require(ticket.clientCode in clientsById)
        require(ticket.ticketNumber.length in 1..255 && ticket.ticketNumber == ticket.ticketNumber.trim().uppercase())
        require(ticket.description.orEmpty().length <= 2000)
    }

    val dates = days.rows()
    require(dates.size == 7)
    dates.forEachIndexed { index, day ->
        require(day.date == start.plus(index, DateTimeUnit.DAY).toString())
        val entries = day.activities.rows()
        require(day.revision >= 0 && (day.persisted || day.revision == 0L && entries.isEmpty()))
        for (entry in entries) {
            require(entry.origin in setOf("ANDROID", "WEB", "IMPORT"))
            require(owner.recordsTimes == (entry.startSecond != null))
            register(entry.id, entry.revision)
            val project = requireNotNull(projectsById[entry.projectCode])
            val client = clientsById.getValue(project.clientCode)
            val duration = entry.durationSeconds
            require(duration > 0 && duration % step == 0L && entry.notes.orEmpty().length <= 2000)
            entry.startSecond?.let {
                require(it in 0..86399 && it % step == 0L && duration <= 86400 - it)
            }
            val numbers = entry.numbers
            require(numbers.distinct().size == numbers.size)
            require(numbers.all { ticketsById[it]?.clientCode == client.clientCode })
            require(entry.ready == (client.ticketPolicy == "OPTIONAL" || numbers.size == 1))
        }
    }
}
