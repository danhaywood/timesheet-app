package timesheet.shared

import com.apollographql.apollo.api.CustomScalarAdapters
import com.apollographql.apollo.api.json.BufferedSinkJsonWriter
import kotlinx.serialization.json.*
import okio.Buffer
import timesheet.shared.graphql.TypedWeekQuery
import kotlin.test.*

class WeekTest {
    private val monday = "2026-12-14"
    private val dan = "00000000-0000-0000-0000-000000000001"
    private val request = WeekRequest(dan, monday)
    private val body = samples.getValue("dan.response.json")

    @Test fun matchesIndependentWeeks() {
        for (name in listOf("andi", "dan", "seb")) {
            val expected = Json.parseToJsonElement(samples.getValue("$name.json")).jsonObject
            val owner = expected.getValue("owner").jsonObject.getValue("id").jsonPrimitive.content
            val week = WeekRequest(owner, monday).decode(samples.getValue("$name.response.json").encodeToByteArray())
            val buffer = Buffer()
            val model = TypedWeekQuery.Data(TypedWeekQuery.Simple(TypedWeekQuery.Timesheet_WeeklyEditor(week)))
            TypedWeekQuery(owner, monday).adapter().toJson(BufferedSinkJsonWriter(buffer), CustomScalarAdapters.Empty, model)
            val actual = Json.parseToJsonElement(buffer.readUtf8()).jsonObject.getValue("simple").jsonObject
                .getValue("timesheet_WeeklyEditor").jsonObject.getValue("typedWeek").jsonObject
            val projects = actual.getValue("projects").jsonArray.mapIndexed { index, row ->
                val aliases = week.projects!![index]!!.aliasValues.map { JsonPrimitive(it) }
                JsonObject(row.jsonObject + ("aliases" to JsonArray(aliases)))
            }
            val days = actual.getValue("days").jsonArray.map { day ->
                val entries = day.jsonObject.getValue("activities").jsonArray.map { activity ->
                    val numbers = activity.jsonObject.getValue("ticketNumbers").jsonArray.map { it.jsonObject.getValue("value") }
                    JsonObject(activity.jsonObject + ("ticketNumbers" to JsonArray(numbers)))
                }
                JsonObject(day.jsonObject + ("activities" to JsonArray(entries)))
            }
            assertEquals(expected, JsonObject(actual + ("projects" to JsonArray(projects)) + ("days" to JsonArray(days))))
        }
    }

    @Test fun precision() {
        val data = body.replaceFirst("\"revision\":1", "\"revision\":9007199254740993")
        assertEquals(9007199254740993L, request.decode(data.encodeToByteArray()).owner.revision)
    }

    private fun reject(before: String, after: String) {
        assertTrue(before in body)
        assertFails { request.decode(body.replaceFirst(before, after).encodeToByteArray()) }
    }

    @Test fun incompleteOrMismatched() {
        reject("{", """{"errors":[{"message":"partial"}],""")
        reject("\"days\":", "\"other\":")
        reject("\"clients\":[", "\"clients\":[null,")
        reject("\"ticketPrefix\":null", "\"omitted\":null")
        reject("\"notes\":null", "\"omitted\":null")
        reject("2026-12-15", monday)
        reject("\"revision\":0", "\"revision\":1")
        reject("\"revision\":1", "\"revision\":-1")
        assertFails { request.decode(samples.getValue("seb.response.json").encodeToByteArray()) }
        assertFails { WeekRequest(dan, "2026-12-07").decode(body.encodeToByteArray()) }
        assertFails { WeekRequest(dan, "2026-12-15") }
        assertFails { WeekRequest("Dan", monday) }
    }

    @Test fun references() {
        fun id(end: String) = dan.dropLast(2) + end
        reject(id("07"), id("06"))
        reject("""{"value":"WI#001"}""", """{"value":"PF-001"}""")
        reject(""""projectCode":"TDA1"""", """"projectCode":"UNKNOWN"""")
        reject("\"001\"", "\"WI#001\"")
        reject("#4772E8", "invalid")
        reject("\"WI#\"", "\"wi#\"")
    }

    @Test fun invalidPlacementAndReadiness() {
        val overlapping = request.decode(body.replace("39600", "36000").encodeToByteArray())
        assertEquals(2, overlapping.days!!.last()!!.activities!!.count { it!!.startSecond == 36000 })
        reject("\"recordsTimes\":true", "\"recordsTimes\":false")
        reject("\"recordsTimes\":true", "\"omitted\":true")
        reject("\"origin\":\"WEB\"", "\"origin\":\"OTHER\"")
        reject("\"startSecond\":14400", "\"startSecond\":null")
        reject("39600", "39601")
        reject("\"durationSeconds\":900", "\"durationSeconds\":1800")
        reject("\"durationSeconds\":3600", "\"durationSeconds\":1680")
        reject("\"ready\":false", "\"ready\":true")
    }
}
