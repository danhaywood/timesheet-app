package timesheet

import kotlinx.datetime.LocalDate
import kotlinx.serialization.json.*
import timesheet.shared.*
import timesheet.shared.graphql.TypedWeekQuery.*

const val OWNERS = """{"query":"query Owners{simple{timesheet_WeeklyEditor{ownerChoices}}}"}"""

data class Choices(val names: Map<String, String>, val preferred: String?) {
    fun select(previous: String?) = previous?.takeIf { it in names } ?: preferred ?: names.keys.firstOrNull()

    companion object {
        fun decode(bytes: ByteArray): Choices {
            val root = Json.parseToJsonElement(bytes.decodeToString(throwOnInvalidSequence = true)).jsonObject
            require("errors" !in root)
            val payload = root.getValue("data").jsonObject.getValue("simple").jsonObject
                .getValue("timesheet_WeeklyEditor").jsonObject.getValue("ownerChoices").jsonPrimitive.content
            val result = Json.parseToJsonElement(payload).jsonObject
            val rows = result.getValue("owners").jsonArray
            val names = rows.associate {
                it.jsonObject.getValue("id").jsonPrimitive.content to it.jsonObject.getValue("name").jsonPrimitive.content
            }
            val preferred = result["preferred"]?.jsonPrimitive?.contentOrNull
            require(names.size == rows.size && (preferred == null || preferred in names))
            return Choices(names, preferred)
        }
    }
}

val EntryBase.end get() = start?.let { it + seconds.toInt() }
fun hours(seconds: Long): String {
    val hundredths = (seconds + 18) / 36
    return "${hundredths / 100}.${(hundredths % 100).toString().padStart(2, '0')}"
}

fun wallTime(seconds: Int) = clock(seconds / 60) +
    if (seconds % 60 == 0) "" else ":" + (seconds % 60).toString().padStart(2, '0')

fun parseTime(value: String): Int {
    require(Regex("([01]?\\d|2[0-3]):[0-5]\\d(:[0-5]\\d)?|24:00").matches(value)) { "Enter a time such as 09:15" }
    val parts = value.split(':').map { it.toInt() }
    return parts[0] * 3600 + parts[1] * 60 + parts.getOrElse(2) { 0 }
}

private fun <T : Any> List<T?>?.rows() = requireNotNull(this).requireNoNulls()

class ConnectedWeek(data: TypedWeek, val owners: Map<String, String>) {
    val owner = data.owner
    val minuteRule = owner.wholeMinutes
    val step = owner.incrementSeconds
    private val clients = data.clients.rows().associateBy { it.clientCode }
    val projects = data.projects.rows().associate { p ->
        val c = clients.getValue(p.clientCode)
        p.projectCode to ProjectBase(p.projectCode, p.revision, p.name, c.clientCode, c.name, c.revision, p.colour, p.active, c.ticketPrefix)
    }
    val tickets = data.tickets.rows().associateBy { it.ticketNumber }
    val days = data.days.rows().map { day ->
        DayBase(day.date, day.persisted, day.revision, day.activities.rows().map { a ->
            val links = a.numbers
            val status = when {
                a.ready -> "Ready"
                links.isEmpty() -> "Missing work item"
                else -> "Multiple work items"
            }
            EntryBase(a.id, a.revision, a.projectCode, a.startSecond, a.durationSeconds, a.notes, status, links)
        })
    }
    val entries = days.flatMap { it.entries }
    // Keep read-only provenance outside the mutable Save payload.
    val origins = data.days.rows().flatMap { it.activities.rows() }.associate { it.id to it.origin }
    val layouts = days.associate { it.date to DayLayout(it.entries, origins) }
    val total = entries.sumOf { it.seconds }
    fun projectTotal(id: String) = entries.filter { it.project == id }.sumOf { it.seconds }
    fun eligible(project: String) = tickets.values.filter { it.clientCode == projects[project]?.client }
    fun adjacent(day: DayBase, row: EntryBase?) = row?.end?.let { end ->
        day.entries.singleOrNull { it.start == end }?.takeIf { day.entries.count { it.end == end } == 1 }
    }
}

fun initialMonday(date: String, today: LocalDate): LocalDate =
    (if (date.isBlank()) today else runCatching { LocalDate.parse(date) }.getOrDefault(today)).monday()

data class Selection(val monday: LocalDate, val owner: String?)

class LoadGate {
    private var sequence = 0
    fun begin() = ++sequence
    fun current(request: Int) = request == sequence
}

data class Draft(
    val day: DayBase, val row: EntryBase?, val project: String,
    val from: String, val until: String, val amount: String,
    val notes: String, val tickets: Set<String>, val number: String = "",
    val newNumbers: List<String> = emptyList(),
    val deleting: Boolean = false, val boundary: Boolean = false, val transfer: LinkTransfer? = null
) {
    companion object {
        fun open(week: ConnectedWeek, day: DayBase, row: EntryBase?) = Draft(day, row,
            row?.project ?: week.projects.values.firstOrNull { it.active }?.id.orEmpty(),
            row?.start?.let(::wallTime).orEmpty(), row?.end?.let(::wallTime).orEmpty(),
            row?.let { if (week.minuteRule) (it.seconds / 60).toString() else hours(it.seconds) }.orEmpty(),
            row?.notes.orEmpty(), row?.ticketNumbers?.toSet().orEmpty())
    }

    fun enteredNumber(week: ConnectedWeek, input: String = number): String {
        val code = input.trim().uppercase()
        val prefix = week.projects[project]?.ticketPrefix ?: return code
        return if (code.isNotEmpty() && code.all { it in '0'..'9' } && !code.startsWith(prefix))
            prefix + code else code
    }

    fun addNumber(week: ConnectedWeek) = stage(week, enteredNumber(week))

    private fun stage(week: ConnectedWeek, trimmed: String): Draft {
        if (trimmed.length > 255 || ',' in trimmed) return this
        if (trimmed.isEmpty() || newNumbers.any { it.equals(trimmed, ignoreCase = true) })
            return copy(number = "")
        val existing = week.eligible(project).singleOrNull {
            it.ticketNumber.equals(trimmed, ignoreCase = true)
        }
        return if (existing == null) copy(number = "", newNumbers = newNumbers + trimmed)
            else copy(number = "", tickets = tickets + existing.ticketNumber)
    }

    fun selectProject(week: ConnectedWeek, id: String) =
        if (week.projects[project]?.client == week.projects[id]?.client) copy(project = id)
        else copy(project = id, tickets = emptySet(), number = "", newNumbers = emptyList())

    fun incompatibleTickets(week: ConnectedWeek) =
        tickets.filter { week.tickets[it]?.clientCode != week.projects[project]?.client }

    fun keepSavedMembership(): Draft {
        val saved = requireNotNull(row)
        return copy(project = saved.project, tickets = saved.ticketNumbers.toSet(),
            number = "", newNumbers = emptyList())
    }

    fun canMoveBoundary(week: ConnectedWeek) =
        week.adjacent(day, row) != null && this == open(week, day, row)

    fun refreshed(week: ConnectedWeek, current: DayBase): Draft? {
        val entry = current.entries.find { it.id == row?.id }
        if (row != null && entry == null) return null
        if (boundary) {
            val right = week.adjacent(day, row) ?: return null
            if (week.adjacent(current, entry)?.id != right.id) return null
        }
        if (transfer != null && (current.entries.none { it.id == transfer.destination } ||
                entry?.ticketNumbers?.none { it == transfer.ticketNumber } != false)) return null
        val original = open(week, day, row)
        val latest = open(week, current, entry)
        val merged = copy(day = current, row = entry, newNumbers = emptyList(),
            project = if (project == original.project && entry != null) entry.project else project,
            notes = if (notes == original.notes) latest.notes else notes,
            tickets = (latest.tickets - (original.tickets - tickets)) + (tickets - original.tickets),
            from = if (from == original.from) latest.from else from,
            until = if (until == original.until) latest.until else until,
            amount = if (amount == original.amount) latest.amount else amount)
        // A staged number may have been created and allocated in Wicket meanwhile.
        return newNumbers.fold(merged) { draft, staged ->
            draft.stage(week, staged.trim().uppercase())
        }.copy(number = number)
    }

    fun command(week: ConnectedWeek, operation: String): DayCommand {
        val kind = when {
            deleting -> EditKind.DELETE
            boundary -> EditKind.BOUNDARY
            row == null -> EditKind.CREATE
            else -> EditKind.CORRECT
        }
        val original = requireNotNull(week.projects[row?.project ?: project]) { "Choose a project" }
        val other = when {
            boundary -> requireNotNull(week.adjacent(day, row)) { "No adjacent activity" }
            transfer != null -> requireNotNull(day.entries.find { it.id == transfer.destination }) { "Destination removed" }
            else -> null
        }
        val target = when {
            other != null -> week.projects.getValue(other.project)
            kind == EditKind.CORRECT && project != original.id -> requireNotNull(week.projects[project])
            else -> null
        }
        val selected = if (deleting || boundary || transfer != null) this else addNumber(week)
        val dependencies = (listOfNotNull(row, other).flatMap { it.ticketNumbers } + selected.tickets).associateWith {
            requireNotNull(week.tickets[it]) { "Ticket $it is no longer available. Review selected tickets." }.revision
        }
        val patch = when {
            deleting || boundary -> null
            transfer != null -> DayPatch()
            else -> patch(week, selected)
        }
        if (boundary) {
            val left = requireNotNull(row)
            val right = requireNotNull(other)
            val at = parseTime(until)
            val start = requireNotNull(left.start)
            val end = requireNotNull(right.end)
            require(at > start && at < end && at % week.step == 0L) {
                "Choose a boundary inside both entries’ combined span using the owner's increment."
            }
            // The proposed pair still touches, so compare only with third parties.
            val rest = day.entries.filter { it.id != left.id && it.id != right.id }
            checkClashes(rest, left, start, at)
            checkClashes(rest, right, at, end)
        }
        return DayCommand(operation, week.owner.id, kind, day, original, row?.id,
            if (boundary) other?.id else null, if (boundary) parseTime(until) else null,
            patch, target, transfer, dependencies)
    }

    private fun patch(week: ConnectedWeek, selected: Draft): DayPatch {
        val start = from.takeIf { it.isNotBlank() }?.let(::parseTime)
        require(week.owner.recordsTimes == (start != null)) { "Check the owner’s time recording policy" }
        val seconds = if (start != null) {
            (parseTime(until) - start).toLong()
        } else if (week.minuteRule) {
            requireNotNull(amount.toIntOrNull()) { "Enter whole minutes" } * 60L
        } else {
            require(Regex("\\d{1,10}(\\.\\d{1,2})?").matches(amount)) { "Enter decimal hours" }
            amount.substringBefore('.').toLong() * 3600 + amount.substringAfter('.', "").padEnd(2, '0').toInt() * 36L
        }
        require(start != 86400) { "Only the end can be 24:00" }
        require(seconds > 0 && seconds % week.step == 0L && (start ?: 0) % week.step == 0L) {
            if (week.minuteRule) "Use positive whole minutes" else "Use increments of ${hours(week.step)} h"
        }
        if (start != null) checkClashes(day.entries, row, start, start + seconds.toInt())
        require(notes.length <= 2000) { "Use at most 2000 characters" }
        val prior = row?.ticketNumbers?.toSet().orEmpty()
        require(newNumbers.none { enteredNumber(week, it) != it }) {
            "The client prefix changed. Remove and re-enter the affected numeric tickets before saving."
        }
        require(enteredNumber(week).length <= 255) { "Use at most 255 characters including the ticket prefix" }
        require(',' !in enteredNumber(week)) { "Enter one ticket number without commas" }
        require(selected.incompatibleTickets(week).isEmpty()) {
            "Review tickets for the selected client"
        }
        val membership = if (selected.tickets == prior && selected.newNumbers.isEmpty()) Field.Unchanged else
            Field.Set(selected.tickets.toList() + selected.newNumbers)
        return DayPatch(
            if (start == row?.start) Field.Unchanged else Field.Set(start),
            if (seconds == row?.seconds) Field.Unchanged else Field.Set(seconds),
            if (notes == row?.notes.orEmpty()) Field.Unchanged else Field.Set(notes.ifEmpty { null }),
            membership
        )
    }
}
