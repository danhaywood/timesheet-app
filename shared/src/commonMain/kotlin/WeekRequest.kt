package timesheet.shared

import com.apollographql.apollo.api.composeJsonRequest
import com.apollographql.apollo.api.json.BufferedSinkJsonWriter
import com.apollographql.apollo.api.json.BufferedSourceJsonReader
import com.apollographql.apollo.api.parseResponse
import kotlinx.datetime.*
import kotlinx.serialization.json.*
import okio.Buffer
import timesheet.shared.graphql.TypedWeekQuery

internal val uuid = Regex("[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}")

/** A request owns the expected scope. Its response cannot select a different owner or week. */
class WeekRequest(owner: String, monday: String) {
    private val query = TypedWeekQuery(owner, monday)
    private val start = LocalDate.parse(monday)

    init {
        require(uuid.matches(owner))
        require(monday.length == 10 && start.toString() == monday && start.dayOfWeek == DayOfWeek.MONDAY)
    }

    fun body(): String {
        val buffer = Buffer()
        query.composeJsonRequest(BufferedSinkJsonWriter(buffer))
        return buffer.readUtf8()
    }

    fun decode(bytes: ByteArray): TypedWeekQuery.TypedWeek {
        val response = query.parseResponse(BufferedSourceJsonReader(Buffer().write(bytes)))
        require(response.exception == null && !response.hasErrors()) { "Incomplete TypedWeek response" }
        val week = requireNotNull(response.data?.simple?.timesheet_WeeklyEditor?.typedWeek)
        require(week.owner.id == query.owner)
        checkSelectedFields(bytes)
        week.validate(start)
        return week
    }
}

// Apollo maps an absent nullable field and an explicit null to the same Kotlin value.
// Inspect presence without converting JSON numbers through JavaScript's Number.
private fun checkSelectedFields(bytes: ByteArray) {
    val root = Json.parseToJsonElement(bytes.decodeToString(throwOnInvalidSequence = true)).jsonObject
    val week = root.getValue("data").jsonObject.getValue("simple").jsonObject
        .getValue("timesheet_WeeklyEditor").jsonObject.getValue("typedWeek").jsonObject
    fun JsonElement.selected(vararg fields: String) {
        for (field in fields) require(field in jsonObject) { "Missing selected field $field" }
    }
    week.getValue("clients").jsonArray.forEach { it.selected("ticketPrefix") }
    week.getValue("projects").jsonArray.forEach { it.selected("description") }
    week.getValue("tickets").jsonArray.forEach { it.selected("summary", "description") }
    for (day in week.getValue("days").jsonArray) {
        day.selected("id")
        for (activity in day.jsonObject.getValue("activities").jsonArray) {
            activity.selected("startSecond", "notes")
            activity.jsonObject.getValue("links").jsonArray.forEach { it.selected("allocatedSeconds") }
        }
    }
}
