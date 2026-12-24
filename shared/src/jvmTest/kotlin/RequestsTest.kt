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

    @Test fun approvedActivityRequests() {
        fun sample(name: String) = Json.parseToJsonElement(samples.getValue("activity-$name.request.json")).jsonObject
        val input = sample("write").getValue("variables").jsonObject.getValue("input").jsonPrimitive.content
        val c = Json.decodeFromString<ActivityCommand>(input)
        val scope = CatalogueIdentity("https://test.example",c.ownerId,c.datasetId,c.restoreId)
        val cursor = sample("changes").getValue("variables").jsonObject.getValue("cursor").jsonPrimitive.content
        for ((name,body) in mapOf("snapshot" to ActivityRead(scope).body(),
            "changes" to ActivityRead(scope,cursor).body(), "write" to ActivityWrite(c).body())) {
            assertTrue(matches(Json.parseToJsonElement(body).jsonObject,sample(name)))
        }
    }

    @Test fun approvedCatalogueRequests() {
        fun sample(name: String) = Json.parseToJsonElement(samples.getValue("$name.request.json")).jsonObject
        assertTrue(matches(Json.parseToJsonElement(MyCatalogueRequest.body()).jsonObject, sample("catalogue")))
        val write = sample("catalogue-write")
        val cmd = Json.decodeFromString<CatalogueCommand>(write.getValue("variables").jsonObject.getValue("input").jsonPrimitive.content)
        assertTrue(matches(Json.parseToJsonElement(CatalogueWriteRequest(cmd).body()).jsonObject, write))
    }

    @Test fun approvedMobileRequest() {
        val approved = Json.parseToJsonElement(samples.getValue("mobile.request.json")).jsonObject
        val body = MyWeekRequest("2026-12-14").body()
        assertTrue(matches(Json.parseToJsonElement(body).jsonObject, approved))
        assertEquals(samples.getValue("mobile.apollo.json").trimEnd(), body)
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
