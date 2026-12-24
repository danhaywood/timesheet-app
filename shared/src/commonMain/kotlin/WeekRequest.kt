package timesheet.shared

import com.apollographql.apollo.api.composeJsonRequest
import com.apollographql.apollo.api.json.BufferedSinkJsonWriter
import com.apollographql.apollo.api.json.BufferedSourceJsonReader
import com.apollographql.apollo.api.parseResponse
import kotlinx.datetime.*
import kotlinx.serialization.json.*
import okio.Buffer
import timesheet.shared.graphql.TypedWeekQuery
import timesheet.shared.graphql.MyWeekQuery
import com.apollographql.apollo.api.Operation

internal val uuid = Regex("[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}")

/** A request owns the expected scope. Its response cannot select a different owner or week. */
class WeekRequest(owner: String, monday: String) {
    private val query = TypedWeekQuery(owner, monday)
    private val start = localMonday(monday)
    init { require(uuid.matches(owner)) }

    fun body(): String = query.requestBody()

    fun decode(bytes: ByteArray) = decodeWeek(bytes, start, query.owner)
}

/** Send only over the configured private HTTPS connection with the mobile marker. */
class MyWeekRequest(monday: String, private val expectedOwner: String? = null) {
    private val query = MyWeekQuery(monday)
    private val start = localMonday(monday)
    init { require(expectedOwner == null || uuid.matches(expectedOwner)) }

    fun body(): String = query.requestBody()

    fun decode(bytes: ByteArray): TypedWeekQuery.TypedWeek =
        decodeWeek(bytes, start, expectedOwner).also { require(it.owner.active && it.owner.recordsTimes) }
}

private fun localMonday(monday: String) = LocalDate.parse(monday).also {
    require(monday.length == 10 && it.toString() == monday && it.dayOfWeek == DayOfWeek.MONDAY)
}

internal fun Operation<*>.requestBody(): String {
    val buffer = Buffer()
    composeJsonRequest(BufferedSinkJsonWriter(buffer))
    return buffer.readUtf8()
}

private fun decodeWeek(bytes: ByteArray, start: LocalDate, expectedOwner: String?): TypedWeekQuery.TypedWeek {
    // MyWeek aliases its result to typedWeek. Only the response adapter is used here.
    val adapter = TypedWeekQuery(expectedOwner.orEmpty(), start.toString())
    val response = adapter.parseResponse(BufferedSourceJsonReader(Buffer().write(bytes)))
    require(response.exception == null && !response.hasErrors()) { "Incomplete weekly response" }
    val week = requireNotNull(response.data?.simple?.timesheet_WeeklyEditor?.typedWeek)
    require(expectedOwner == null || week.owner.id == expectedOwner)
    checkSelectedFields(bytes)
    week.validate(start)
    return week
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
        day.selected("persisted")
        for (activity in day.jsonObject.getValue("activities").jsonArray) {
            activity.selected("startSecond", "notes")
        }
    }
}
