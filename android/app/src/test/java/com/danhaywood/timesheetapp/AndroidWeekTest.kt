package com.danhaywood.timesheetapp

import java.time.LocalDate
import java.util.UUID
import org.junit.Assert.*
import org.junit.Test

class AndroidWeekTest {
    private val dan = UUID.fromString("00000000-0000-0000-0000-000000000001")
    private val monday = LocalDate.parse("2026-12-14")
    private fun sample(name: String) = javaClass.getResource("/$name.response.json")!!.readText()
    private val raw = sample("dan")
    private fun read(text: String) = previewWeek(dan, monday, text.toByteArray())

    @Test fun isolatedWeek() {
        val week = read(raw.replaceFirst("\"revision\":1", "\"revision\":9007199254740993"))
        assertEquals(9007199254740993L, week.owner.revision)
        assertEquals(listOf("Old", "Historic"), week.aliases.map { it.alias })
        assertNull(week.clients.single { it.name == "ECP" }.ticketPrefix)
        assertNull(week.projects.first().description)
        assertEquals(listOf("WI#001", "001", "WI#001"), week.tickets.map { it.number })
        assertEquals(7, week.days.size)
        assertEquals("day/2026-12-20", week.references.single { it.record.startsWith("day/") }.record)
        assertTrue(week.references.all { it.owner == dan.toString() && !it.record.endsWith(it.serverId) })
        val sunday = week.days.last()
        assertEquals(1440, sunday.entries.single { it.start == 1425 }.end)
        assertTrue(sunday.entries.single { it.unscheduledSeconds == 2700L }.nullNotes)
        assertEquals(3600L, sunday.links.single().allocatedSeconds)
    }

    @Test fun rejectEntireResponse() {
        for (input in listOf(sample("seb"), sample("andi"),
            raw.replaceFirst("{", "{\"errors\":[{\"message\":\"partial\"}],"),
            raw.replaceFirst("\"notes\":null,", ""),
            raw.replaceFirst("\"incrementSeconds\":900", "\"incrementSeconds\":300"))) {
            assertThrows(IllegalArgumentException::class.java) { read(input) }
        }
        assertThrows(IllegalArgumentException::class.java) {
            previewWeek(dan, monday.plusWeeks(1), raw.toByteArray())
        }
    }
}
