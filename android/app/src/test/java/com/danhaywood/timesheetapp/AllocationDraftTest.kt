package com.danhaywood.timesheetapp

import org.junit.Assert.*
import org.junit.Test

class AllocationDraftTest {
    private val entry = Allocation(Project.Alpha, 600, 660)
    private val left = Allocation(Project.Beta, 540, 570)
    private val right = Allocation(Project.Gamma, 720, 735)

    @Test fun fixedLimitsAndIndependentFallbacks() {
        for (before in listOf(left, null)) for (after in listOf(right, null)) {
            val draft = AllocationDraft(entry, listOfNotNull(before, entry, after))
            draft.adjust(true, 584f)
            draft.adjust(false, 691f)
            assertEquals(entry.copy(start = 585, end = 690), draft.value)
            draft.adjust(true, 0f)
            draft.adjust(false, 2000f)
            assertEquals(before?.end ?: 480, draft.value.start)
            assertEquals(after?.start ?: 780, draft.value.end)
        }
    }

    @Test fun clampToDayAndKeepOneSlot() {
        val draft = AllocationDraft(entry.copy(start = 315, end = 1425), emptyList())
        assertEquals(300, draft.lower)
        assertEquals(1440, draft.upper)
        draft.adjust(true, 1440f)
        assertEquals(1410, draft.value.start)
        draft.adjust(false, 300f)
        assertEquals(1425, draft.value.end)
        val fixed = AllocationDraft(entry.copy(end = 615), listOf(left.copy(end = 600), right.copy(start = 615)))
        assertEquals(1, fixed.slots)
    }
}
