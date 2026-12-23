package com.danhaywood.timesheetapp

import java.net.SocketTimeoutException
import java.time.LocalDate
import kotlinx.coroutines.runBlocking
import okio.Buffer
import org.junit.Assert.*
import org.junit.Test

class MobileReadTest {
    private val origin = "https://mini.example.ts.net"
    private val monday = LocalDate.parse("2026-12-14")
    private val dan = "00000000-0000-0000-0000-000000000001"
    private fun sample(file: String) = javaClass.getResource("/mobile.$file.json")!!.readText().trim()
    private val raw = sample("response")
    private fun reply(text: String) = MobileReply(200, text.toByteArray())

    @Test fun onlyServeOrigins() {
        assertEquals(origin, serveOrigin(" HTTPS://Mini.Example.ts.net:443/ "))
        for (bad in listOf("http://mini.example.ts.net", "https://example.ts.net", "$origin.invalid",
            "https://me@mini.example.ts.net", "$origin:8443", "$origin/graphql", "$origin?",
            "$origin#x", "$origin/%2e", "$origin:", "", "https://mini.example.ts.net@evil.com")) {
            assertNull(bad, serveOrigin(bad))
        }
    }

    @Test fun approvedRequestFromMondayThroughSunday() = runBlocking {
        for (day in listOf(monday, monday.plusDays(6))) {
            val result = checkWeek(origin, setOf(dan), day) { request ->
                assertEquals("$origin/graphql", request.url.toString())
                assertEquals("POST", request.method)
                assertEquals(setOf("X-Timesheet-Mobile"), request.headers.names())
                assertEquals(listOf("1"), request.headers("X-Timesheet-Mobile"))
                assertEquals("application/json", request.body!!.contentType()!!.toString().substringBefore(';'))
                assertEquals(sample("apollo"), Buffer().also { request.body!!.writeTo(it) }.readUtf8())
                reply(raw)
            }
            assertEquals(VerifiedOwner(dan, "Dan"), result)
        }
    }

    @Test fun firstReadCanBeEmpty() = runBlocking {
        val empty = raw.substringBefore("2026-12-20") +
            """2026-12-20","persisted":false,"revision":0,"activities":[]}]}}}}}"""
        assertEquals(dan, checkWeek(origin, emptySet(), monday) { reply(empty) }.id)
    }

    private fun fails(reason: CheckFailure, ids: Set<String> = emptySet(), transport: MobileTransport) {
        val error = assertThrows(CheckException::class.java) {
            runBlocking { checkWeek(origin, ids, monday, transport) }
        }
        assertEquals(reason, error.reason)
    }

    @Test fun rejectInvalidResponses() {
        for (bad in listOf("{", raw.replaceFirst("{", """{"errors":[{"message":"private"}],"""),
            raw.replaceFirst("2026-12-14", "2026-12-07"), raw.replaceFirst("900", "600"),
            raw.replaceFirst("true", "false"), raw.replaceFirst(""""name":"Dan",""", ""))) {
            fails(CheckFailure.Invalid) { reply(bad) }
        }
        val other = dan.dropLast(1) + "2"
        fails(CheckFailure.Invalid, setOf(other)) { reply(raw) }
        fails(CheckFailure.Invalid, setOf(dan, other)) { error("Unexpected request") }
    }

    @Test fun distinguishFailures() {
        fails(CheckFailure.Identity) { MobileReply(401) }
        fails(CheckFailure.Denied) { MobileReply(403) }
        for (code in listOf(301, 307, 500)) fails(CheckFailure.Network) { MobileReply(code) }
        fails(CheckFailure.Network) { throw SocketTimeoutException() }
        fails(CheckFailure.Network) { throw javax.net.ssl.SSLHandshakeException("TLS") }
    }
}
