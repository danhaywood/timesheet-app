package com.danhaywood.timesheetapp

import org.junit.Assert.assertEquals
import org.junit.Test
import timesheet.shared.WeekRequest
import timesheet.shared.aliasValues

class SharedWeekTest {
    @Test fun readApplicationResponse() {
        val bytes = requireNotNull(javaClass.getResourceAsStream("/dan.response.json")).use { it.readBytes() }
        val request = WeekRequest("00000000-0000-0000-0000-000000000001", "2026-12-14")
        val week = request.decode(bytes)
        val retired = week.projects!!.requireNoNulls().single { it.name == "OLD" }
        assertEquals(listOf("Old", "Historic"), retired.aliasValues)
        val entry = week.days!!.last()!!.activities!!.requireNoNulls().single { it.startSecond == 36000 }
        assertEquals("WI#001", entry.ticketNumbers!!.single()!!.value)
    }
}
