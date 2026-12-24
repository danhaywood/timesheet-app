package com.danhaywood.timesheetapp

import kotlinx.coroutines.runBlocking
import okio.Buffer
import org.junit.Assert.*
import org.junit.Test
import timesheet.shared.CatalogueDecision.*
import timesheet.shared.CatalogueIdentity

class CatalogueDownloadTest {
    private val origin = "https://mini.example.ts.net"
    private val owner = WeekOwner("00000000-0000-0000-0000-000000000001", 1, "Dan", true, 900, true, true)
    private val sample = javaClass.getResource("/catalogue.response.json")!!.readText()
    private val identity = CatalogueIdentity(origin, owner.id, owner.id.dropLast(1)+"2", owner.id.dropLast(1)+"3")

    @Test fun privateRead() = runBlocking {
        val result = downloadCatalogue(origin, owner) { request ->
            assertEquals("1", request.header("X-Timesheet-Mobile"))
            val body = Buffer().also { request.body!!.writeTo(it) }.readUtf8()
            assertEquals(timesheet.shared.MyCatalogueRequest.body(), body)
            assertTrue(body.contains("\"operationName\":\"MyCatalogue\""))
            assertTrue(body.contains("\"variables\":{}"))
            MobileReply(200, sample.replace("\"revision\":1,", "\"revision\":9007199254740993,").toByteArray())
        }
        assertTrue(result.snapshot.references.any { it.revision == 9007199254740993L })
        assertEquals(result.generations.keys, result.snapshot.references.map { it.record }.toSet())
        assertTrue(result.tickets.any { it.number == "001" })
        assertTrue(result.tickets.any { it.number == "WI#001" })
    }

    @Test fun ownerChangeRequiresReconnection() = runBlocking {
        val failure = runCatching {
            downloadCatalogue(origin, owner.copy(id = identity.datasetId)) { MobileReply(200, sample.toByteArray()) }
        }.exceptionOrNull() as CheckException
        assertEquals(CheckFailure.WrongOwner, failure.reason)
    }

    @Test fun rejectUnsafeReads() = runBlocking {
        for (reply in listOf(MobileReply(403), MobileReply(404), MobileReply(200, "{}".toByteArray()),
            MobileReply(200, sample.replace("ALL_CATALOGUE", "PARTIAL").toByteArray()))) {
            assertTrue(runCatching { downloadCatalogue(origin, owner) { reply } }.exceptionOrNull() is CheckException)
        }
    }

    @Test fun continuity() {
        val key = "project/OLD"
        val base = mapOf(key to CatalogueVersion(2, emptyMap()))
        val refs = mapOf(key to "original")
        fun compare(saved: CatalogueIdentity?, generation: String = "original", revision: Long = 2) =
            compareCatalogue(identity, Binding(origin, owner.id), saved, base,
                mapOf(key to CatalogueVersion(revision, emptyMap())), emptySet(), refs,
                mapOf(key to generation), emptyList(), emptyMap())
        assertEquals(REVIEW, compare(null).decision)
        assertEquals(READY, compare(identity).decision)
        assertEquals(REVIEW, compare(identity, revision = 1).decision)
        assertEquals(REVIEW, compare(identity.copy(restoreId = owner.id)).decision)
        assertTrue(key in compare(identity, "replacement", 0).exceptions)
        for (saved in listOf(identity.copy(origin = "https://other.example.ts.net"),
            identity.copy(ownerId = identity.datasetId), identity.copy(datasetId = owner.id)))
            assertEquals(RECONNECT, compare(saved).decision)
        assertEquals(CONFIRM_FIRST_ASSOCIATION, compareCatalogue(identity, Binding(origin, owner.id), null,
            base, base, emptySet(), emptyMap(), refs, emptyList(), emptyMap()).decision)
    }
}
