package com.danhaywood.timesheetapp

import org.junit.Assert.*
import org.junit.Test

class ClientTest {
    @Test fun compareNamesIndependentlyOfIdentityAndInclusion() {
        val original = Client(name = "North Star")
        val clients = listOf(original)
        assertTrue(original.included)
        assertNotNull(Client(name = "  ").problem(clients))
        assertNotNull(Client(name = " north   STAR ", included = false).problem(clients))
        val renamed = original.copy(name = "NORTH STAR", included = false)
        assertNull(renamed.problem(clients))
        assertEquals(original.id, renamed.id)
    }
}
