package timesheet

import kotlinx.datetime.LocalDate
import kotlinx.serialization.json.*

const val WEEK_QUERY = "query Week(\$input:String!){simple{timesheet_WeeklyEditor{week(request:\$input)}}}"
const val SAVE_QUERY = "mutation Save(\$input:String!){timesheet_WeeklyEditor__submit(command:\$input)}"

fun JsonObject.text(key: String) = get(key)?.jsonPrimitive?.contentOrNull
fun JsonObject.list(key: String) = getValue(key).jsonArray.map { it.jsonObject }
val JsonObject.id get() = getValue("id").jsonPrimitive.content
val JsonObject.seconds get() = getValue("seconds").jsonPrimitive.long
val JsonObject.start get() = text("start")?.toInt()
val JsonObject.end get() = start?.let { it + seconds.toInt() }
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

class ConnectedWeek(val data: JsonObject) {
    val owners = data.list("owners")
    val owner = owners.first { it.id == data.text("owner") }
    val minuteRule = owner.getValue("minutes").jsonPrimitive.boolean
    val step = owner.getValue("step").jsonPrimitive.long
    val projects = data.list("projects").associateBy { it.id }
    val tickets = data.list("tickets").associateBy { it.id }
    val days = data.list("days")
    val entries = days.flatMap { it.list("entries") }
    val total = entries.sumOf { it.seconds }
    fun projectTotal(id: String) = entries.filter { it.text("project") == id }.sumOf { it.seconds }
    fun eligible(project: String) = tickets.values.filter { it.text("client") == projects[project]?.text("client") }
    fun adjacent(day: JsonObject, row: JsonObject?) = row?.end?.let { end ->
        day.list("entries").firstOrNull { it.start == end }
    }
}

fun initialMonday(date: String, today: LocalDate): LocalDate =
    (if (date.isBlank()) today else runCatching { LocalDate.parse(date) }.getOrDefault(today)).monday()

data class Selection(val monday: LocalDate, val owner: String?) {
    fun request() = buildJsonObject {
        put("monday", monday.toString())
        owner?.let { put("owner", it) }
    }
}

class LoadGate {
    private var sequence = 0
    fun begin() = ++sequence
    fun current(request: Int) = request == sequence
}

data class Draft(
    val day: JsonObject, val row: JsonObject?, val project: String,
    val from: String, val until: String, val amount: String,
    val notes: String, val tickets: Set<String>, val number: String = "",
    val newNumbers: List<String> = emptyList(),
    val deleting: Boolean = false, val boundary: Boolean = false
) {
    companion object {
        fun open(week: ConnectedWeek, day: JsonObject, row: JsonObject?) = Draft(day, row,
            row?.text("project") ?: week.projects.values.firstOrNull { it.text("active") == "true" }?.id.orEmpty(),
            row?.start?.let(::wallTime).orEmpty(), row?.end?.let(::wallTime).orEmpty(),
            row?.let { if (week.minuteRule) (it.seconds / 60).toString() else hours(it.seconds) }.orEmpty(),
            row?.text("notes").orEmpty(), row?.list("links")?.map { it.text("ticket")!! }?.toSet().orEmpty())
    }

    fun enteredNumber(week: ConnectedWeek, input: String = number): String {
        val code = input.trim().uppercase()
        val prefix = week.projects[project]?.text("ticketPrefix") ?: return code
        return if (code.isNotEmpty() && code.all { it in '0'..'9' } && !code.startsWith(prefix))
            prefix + code else code
    }

    fun addNumber(week: ConnectedWeek) = stage(week, enteredNumber(week))

    private fun stage(week: ConnectedWeek, trimmed: String): Draft {
        if (trimmed.length > 255) return this
        if (trimmed.isEmpty() || newNumbers.any { it.equals(trimmed, ignoreCase = true) })
            return copy(number = "")
        val existing = week.eligible(project).singleOrNull {
            it.text("number")?.equals(trimmed, ignoreCase = true) == true
        }
        return if (existing == null) copy(number = "", newNumbers = newNumbers + trimmed)
            else copy(number = "", tickets = tickets + existing.id)
    }

    fun selectProject(week: ConnectedWeek, id: String) =
        if (week.projects[project]?.text("client") == week.projects[id]?.text("client")) copy(project = id)
        else copy(project = id, tickets = emptySet(), number = "", newNumbers = emptyList())

    fun canMoveBoundary(week: ConnectedWeek) =
        week.adjacent(day, row) != null && this == open(week, day, row)

    fun refreshed(week: ConnectedWeek, current: JsonObject): Draft? {
        val entry = current.list("entries").find { it.id == row?.id }
        if (row != null && entry == null) return null
        val original = open(week, day, row)
        val latest = open(week, current, entry)
        val merged = copy(day = current, row = entry, newNumbers = emptyList(),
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

    fun command(week: ConnectedWeek, operation: String): JsonObject = buildJsonObject {
        val kind = when {
            deleting -> "delete"
            boundary -> "boundary"
            row == null -> "create"
            else -> "correct"
        }
        put("owner", week.owner.id)
        put("operation", operation)
        put("kind", kind)
        put("base", day)
        put("project", requireNotNull(week.projects[project]) { "Choose a project" })
        row?.let { put("activity", it.id) }
        if (boundary) {
            put("right", requireNotNull(week.adjacent(day, row)) { "No adjacent activity" }.id)
            put("boundary", parseTime(until))
        } else if (!deleting) {
            val start = from.takeIf { it.isNotBlank() }?.let(::parseTime)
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
            require(notes.length <= 2000) { "Use at most 2000 characters" }
            putJsonObject("patch") {
                put("start", start?.let(::JsonPrimitive) ?: JsonNull)
                put("seconds", seconds)
                if (notes != row?.text("notes").orEmpty()) put("notes", notes.ifEmpty { null })
                val prior = row?.list("links")?.map { it.text("ticket")!! }?.toSet().orEmpty()
                require(newNumbers.none { enteredNumber(week, it) != it }) {
                    "The client prefix changed. Remove and re-enter the affected numeric tickets before saving."
                }
                require(enteredNumber(week).length <= 255) { "Use at most 255 characters including the ticket prefix" }
                val selected = addNumber(week)
                if (selected.tickets != prior || selected.newNumbers.isNotEmpty()) putJsonArray("tickets") {
                    selected.tickets.sorted().forEach { add(week.tickets.getValue(it)) }
                    selected.newNumbers.forEach { number -> addJsonObject { put("number", number) } }
                }
            }
        }
    }
}

fun envelope(query: String, input: JsonObject) = buildJsonObject {
    put("query", query)
    putJsonObject("variables") { put("input", input.toString()) }
}.toString()

fun response(body: String, operation: String? = null): JsonObject {
    val root = Json.parseToJsonElement(body).jsonObject
    require(!root.contains("errors")) { "The server could not confirm the request" }
    val data = root.getValue("data").jsonObject
    val payload = if (operation == null) data.getValue("simple").jsonObject.getValue("timesheet_WeeklyEditor")
        .jsonObject.getValue("week") else data.getValue("timesheet_WeeklyEditor__submit")
    val result = Json.parseToJsonElement(payload.jsonPrimitive.content).jsonObject
    if (operation != null) {
        require(result.text("operation") == operation && result.text("status") in listOf("accepted", "conflict", "invalid"))
        if (result.text("status") == "conflict") result.getValue("current").jsonObject.list("entries")
        require(result.getValue("revision").jsonPrimitive.long >= 0 || result.text("status") == "invalid")
    }
    return result
}
