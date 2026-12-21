package com.danhaywood.timesheetapp

import org.junit.Assert.*
import org.junit.Test

class PendingEditTest {
    private fun edit(from: String?, to: String?, key: String = "entry/a") = PendingEdit(
        from?.let { mapOf(key to it) }.orEmpty(), to?.let { mapOf(key to it) }.orEmpty()
    )

    @Test fun replacementsAndInverses() {
        val first = edit("a", "b")
        val both = first.combine(edit("b", "c"), false)!!
        assertEquals(edit("a", "c"), both)
        assertEquals(first, both.combine(edit("c", "b"), false))
        assertTrue(first.combine(edit("b", "a"), false)!!.targets.isEmpty())
        assertTrue(edit(null, "a").combine(edit("a", null), false)!!.targets.isEmpty())
    }

    @Test fun preserveFrozenUnrelatedAndDiscontinuousOperations() {
        val first = edit("a", "b")
        assertNull(first.combine(edit("b", "a"), true))
        assertNull(first.combine(edit("b", "c", "entry/b"), false))
        assertNull(first.combine(edit("c", "d"), false))
    }

    @Test fun undoingTaggedCreationPreservesTicket() {
        val tagged = PendingEdit(emptyMap(), mapOf("entry/a" to "a", "ticket/t" to "t"))
        assertEquals(edit(null, "t", "ticket/t"), tagged.combine(edit("a", null), false))
    }
}
