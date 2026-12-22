package timesheet.shared

import com.apollographql.apollo.ast.parseAsGQLDocument
import com.apollographql.apollo.ast.toUtf8
import kotlinx.serialization.json.*
import kotlin.test.*

class RequestsTest {
    private fun matches(actual: JsonObject, expected: JsonObject): Boolean {
        val document = actual.getValue("query").jsonPrimitive.content
        return document.length <= 4096 && actual["operationName"] == expected["operationName"] &&
            actual["variables"] == expected["variables"] &&
            document.parseAsGQLDocument().getOrThrow().toUtf8() ==
                expected.getValue("query").jsonPrimitive.content.parseAsGQLDocument().getOrThrow().toUtf8()
    }

    @Test fun approvedRequests() {
        for (owner in listOf("dan", "andi", "seb")) {
            val approved = Json.parseToJsonElement(samples.getValue("$owner.request.json")).jsonObject
            val variables = approved.getValue("variables").jsonObject
            val request = WeekRequest(variables.getValue("owner").jsonPrimitive.content,
                variables.getValue("monday").jsonPrimitive.content)
            assertEquals(samples.getValue("$owner.apollo.json").trimEnd(), request.body())
            val emitted = Json.parseToJsonElement(request.body()).jsonObject
            assertTrue(matches(emitted, approved))
            val query = emitted.getValue("query").jsonPrimitive.content
            for (bad in listOf(query.replace("notes", "name"), query.replace("String!", "Int!"), " ".repeat(4097) + query)) {
                assertFalse(matches(JsonObject(emitted + ("query" to JsonPrimitive(bad))), approved))
            }
            val extra = JsonObject(variables + ("extra" to JsonPrimitive(1)))
            assertFalse(matches(JsonObject(emitted + ("variables" to extra)), approved))
        }
    }
}
