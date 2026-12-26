package com.danhaywood.timesheetapp

import org.junit.Assert.*
import org.junit.Test

class SyncScheduleTest {
    @Test fun quietPeriodAndResume() {
        val state = SyncState(completeAt = 0).edited(0).edited(8000).edited(22000)
        assertEquals(52000L,state.wakeAt)
        assertEquals(3L,state.sequence)
        assertFalse(state.resumeDue(300000,false))
        assertTrue(state.resumeDue(300001,false))
        assertTrue(state.resumeDue(1,true))
        assertTrue(SyncState().resumeDue(1,false))
        assertNull(state.copy(review = true).wakeAt)
        assertNull(state.copy(reconnect = true).wakeAt)
        assertEquals(70000L,state.copy(retryAt = 70000).wakeAt)
    }
}
