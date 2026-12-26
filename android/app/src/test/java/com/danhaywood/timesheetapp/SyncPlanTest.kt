package com.danhaywood.timesheetapp

import org.junit.Assert.*
import org.junit.Test
import timesheet.shared.*
import java.util.UUID

class SyncPlanTest {
    private val base = mapOf("description" to "old", "argb" to 1, "aliases" to listOf("a","b"), "active" to true)
    private fun plan(local: CatalogueFields?, web: CatalogueFields?, generation: String? = "one",
        used: Boolean = false, deleted: Boolean = false) = reconcile(base, local, web, "one", generation,
        if (deleted) listOf(RemovedGeneration("project/TDA1", "one", null)) else emptyList(),
        false, local == null, used)

    @Test fun independentChangesAndCorrections() {
        val local = base + ("argb" to 2) + ("aliases" to listOf("b","a"))
        val web = base + ("description" to null)
        assertEquals(SyncDecision(local + ("description" to null)), plan(local, web))
        assertEquals(SyncDecision(web), plan(web, web))
        assertEquals(SyncDecision(web), plan(web, base))
        assertEquals(setOf("description"), plan(local + ("description" to "phone"), web).displaced)
        assertEquals(SyncDecision(base + ("active" to false)), plan(base, base + ("active" to false)))
    }

    @Test fun presenceAndIdentity() {
        assertNotNull(plan(base, null).hold)
        assertNotNull(plan(base, base, "two", deleted = true).hold)
        assertNotNull(plan(base, null, used = true, deleted = true).hold)
        assertEquals(SyncDecision(null), plan(base, null, deleted = true))
        assertEquals(setOf("record"), plan(null, base + ("argb" to 3)).displaced)
        assertEquals(SyncDecision(base), reconcile(null, base, null, null, null, emptyList(), true, false, false))
        assertEquals(SyncDecision(base), reconcile(null, null, base, null, "two", emptyList(), false, false, false))
    }

    @Test fun wireValuesAndParentOrder() {
        fun id() = UUID.randomUUID().toString()
        val identity = CatalogueIdentity("https://mini.example.ts.net", id(), id(), id())
        val parent = CatalogueParent("DSP", id(), 3)
        val ticket = catalogueCommand(identity,"ticket/WI#001",mapOf("title" to null),id(),0,parent)
        assertEquals("WI#001",ticket.key)
        assertEquals(parent,ticket.parent)
        assertTrue(CatalogueWriteRequest(ticket).body().contains("WI#001"))
        val project = catalogueCommand(identity,"project/TDA1",base + mapOf("name" to "A","position" to 0),null,null,parent)
        assertEquals("\"#000001\"",project.values!!["colour"].toString())
        for (policy in listOf(null,"ITEMISED")) {
            val client = catalogueCommand(identity,"client/DSP", mapOf("name" to "DSP", "included" to true,
                "ticketPolicy" to policy),null,null,null)
            assertEquals(policy ?: "OPTIONAL",client.values!!["ticketPolicy"].toString().trim('"'))
        }
        assertTrue(deliveryOrder("client/DSP",false) < deliveryOrder("ticket/WI#001",false))
        assertTrue(deliveryOrder("client/DSP",true) > deliveryOrder("ticket/WI#001",true))
    }
}
