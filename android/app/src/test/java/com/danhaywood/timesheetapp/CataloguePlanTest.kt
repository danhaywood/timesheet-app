package com.danhaywood.timesheetapp

import org.junit.Assert.*
import org.junit.Test

class CataloguePlanTest {
    private val client = "client/DSP"
    private val project = "project/TDA1"
    private val fields = mapOf("clientCode" to "DSP", "description" to null, "colour" to "blue")
    private val base = mapOf(client to CatalogueVersion(1, mapOf("name" to "DSP")),
        project to CatalogueVersion(1, fields))
    private val local = base.mapValues { it.value.fields }
    private val web = base + (project to CatalogueVersion(2, fields + ("description" to "web")))

    @Test fun protectWholeRecordAndPendingEvenIfValuesMatch() {
        for (working in listOf(fields + ("colour" to "green"), web.getValue(project).fields, fields)) {
            val plan = planCatalogue(base, local + (project to working), web,
                if (working == fields) setOf(project) else emptySet())
            assertFalse(plan.accepts(project))
            assertEquals(setOf(project), plan.deferred.keys)
        }
    }

    @Test fun localDeletionAndCreationBlockDependants() {
        val ticket = "ticket/001"
        val snapshot = web + (ticket to CatalogueVersion(1, mapOf("clientCode" to "DSP")))
        for ((before, now) in listOf(base to (local - client), (base - client) to local)) {
            val plan = planCatalogue(before, now, snapshot, setOf(client))
            assertTrue(ticket in plan.deferred)
            assertFalse(plan.accepts(client))
        }
        assertTrue(project in planCatalogue(base, local, base - project, emptySet()).deferred)
    }

    @Test fun strictRevisionAndOwnership() {
        for (bad in listOf(CatalogueVersion(0, fields), CatalogueVersion(1, fields + ("description" to "")),
            CatalogueVersion(2, fields + ("clientCode" to "ECP")))) {
            assertThrows(IllegalArgumentException::class.java) {
                planCatalogue(base, local, base + (project to bad) + ("client/ECP" to base.getValue(client)), emptySet())
            }
        }
        assertEquals(setOf(project), planCatalogue(base, local, web, emptySet()).updates)
        assertTrue(planCatalogue(base, local, base, emptySet()).updates.isEmpty())
    }
}
