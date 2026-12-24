package com.danhaywood.timesheetapp

import androidx.test.platform.app.InstrumentationRegistry
import java.time.LocalDate
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

internal val setupMonday = LocalDate.parse("2026-12-14")
internal const val setupOrigin = "https://mini.example.ts.net"
internal fun mobileFixture() = InstrumentationRegistry.getInstrumentation().context.assets
    .open("mobile.response.json").bufferedReader().use { it.readText() }

internal suspend fun setupCatalogue(text: String = mobileFixture()) =
    readMobileWeek(setupOrigin, emptySet(), setupMonday, MobileTransport { MobileReply(200, text.toByteArray()) }) { SetupCatalogue(mapAndroidWeek(it)) }

class SetupCatalogueTest {
    @Test fun stableProjection() = runBlocking {
        val text = mobileFixture().replace("\"revision\":1", "\"revision\":9007199254740993")
            .replace("\"summary\":\"Review\",\"description\":\"Review café rota\"",
                "\"summary\":null,\"description\":\"\"")
        val snapshot = setupCatalogue(text)
        val values = snapshot.agreedValues()
        assertEquals(values, setupCatalogue(text).agreedValues())
        assertEquals(snapshot.clients.size + snapshot.projects.size + snapshot.tickets.size, values.size)
        assertEquals(values.keys, snapshot.references.map { it.record }.toSet())
        assertTrue(snapshot.references.all { it.revision == 9007199254740993L })
        assertFalse(JSONObject(values.getValue("client/UNUSED")).getBoolean("included"))
        assertTrue(JSONObject(values.getValue("client/ECP")).isNull("ticketPrefix"))
        val first = JSONObject(values.getValue("project/TDA1"))
        assertEquals(3, first.getInt("position"))
        assertEquals("DSP", first.getString("clientCode"))
        assertTrue(first.isNull("description"))
        val inactive = snapshot.projects.first { !it.active }
        val project = JSONObject(values.getValue("project/${inactive.code}"))
        assertFalse(project.getBoolean("active"))
        assertEquals("[\"Old\",\"Historic\"]", project.getJSONArray("aliases").toString())
        val ticket = JSONObject(values.getValue("ticket/WI#001"))
        assertTrue(ticket.isNull("title"))
        assertEquals("", ticket.getString("description"))
        assertTrue("ticket/001" in values)
    }
}
