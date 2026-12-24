package timesheet.shared

import kotlin.test.*
import kotlinx.serialization.json.*

class CatalogueExchangeTest {
    private val snapshot = samples.getValue("catalogue.response.json")
    private val input = Json.parseToJsonElement(samples.getValue("catalogue-write.request.json")).jsonObject
        .getValue("variables").jsonObject.getValue("input").jsonPrimitive.content
    private val result = samples.getValue("catalogue-write.response.json")
    private val command = Json.decodeFromString<CatalogueCommand>(input)

    @Test fun fullCatalogueOrNothing() {
        val data = MyCatalogueRequest.decode(snapshot.encodeToByteArray())
        assertFalse(data.writable)
        assertTrue(data.tickets.orEmpty().any { it?.ticketNumber == "001" })
        for (bad in listOf(snapshot.replace("ALL_CATALOGUE", "PARTIAL"),
            snapshot.replace("\"complete\":true", "\"complete\":false"),
            snapshot.replaceFirst("\"clientCode\":\"DSP\"", "\"clientCode\":\"OTHER\""),
            snapshot.replaceFirst("\"ticketPrefix\":\"WI#\"", "\"other\":null"),
            snapshot.replaceFirst("\"revision\":2", "\"revision\":-1"),
            snapshot.replace("\"ticketNumber\":\"001\"", "\"ticketNumber\":\"WI#001\""),
            snapshot.replaceFirst("{", "{\"errors\":[{\"message\":\"partial\"}],"))) {
            assertNotEquals(snapshot, bad)
            assertFails { MyCatalogueRequest.decode(bad.encodeToByteArray()) }
        }
    }

    @Test fun frozenDelivery() {
        val request = CatalogueWriteRequest(command)
        assertEquals(request.body(), CatalogueWriteRequest(command).body())
        assertTrue(request.decode(result.encodeToByteArray()).accepted)
        for (bad in listOf(result.replace("000387", "000399"), result.replace("000386", "000399"),
            result.replace("002", "003"), result.replace("ACCEPTED", "CONFLICT"), result.dropLast(3))) {
            assertFails { request.decode(bad.encodeToByteArray()) }
        }
        assertFails { command.copy(action = "UPDATE") }
        assertFails { command.copy(values = buildJsonObject { put("summary", "incomplete") }) }
        val project = command.copy(kind = "PROJECT", key = "TDA3", values = buildJsonObject {
            put("name","TDA3"); put("description", JsonNull); put("aliases", JsonArray(emptyList()))
            put("colour","#4772E8"); put("palettePosition",3); put("active",true)
        })
        assertTrue("TDA3" in CatalogueWriteRequest(project).body())
    }
}
