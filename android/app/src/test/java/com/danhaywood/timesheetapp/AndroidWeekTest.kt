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
        assertEquals(listOf("WI#001", "001", "PF-001"), week.tickets.map { it.number })
        assertEquals(7, week.days.size)
        assertEquals("day/2026-12-20", week.references.single { it.record.startsWith("day/") }.record)
        assertTrue(week.references.all { it.owner == dan.toString() })
        val sunday = week.days.last()
        assertEquals(1440, sunday.entries.single { it.start == 1425 }.end)
        assertTrue(sunday.entries.single { it.start == 240 && it.end == 285 }.nullNotes)
        assertEquals("WI#001", sunday.entries.single { it.start == 600 }.ticketNumbers)
    }

    @Test fun twoTicketsCountOnceAndNeedReview() {
        val text = raw.replaceFirst(""""ready":true,"ticketNumbers":[{"value":"WI#001"}]""",
            """"ready":false,"ticketNumbers":[{"value":"WI#001"},{"value":"001"}]""")
        val day = read(text).days.last()
        val entry = day.entries.single { it.start == 600 }
        assertEquals("WI#001,001", entry.ticketNumbers)
        assertEquals(3600, (entry.end - entry.start) * 60)
        assertEquals(false, day.ready[entry.id])
        assertEquals(true, read(raw).days.last().ready[entry.id])
    }

    @Test fun overlappingOriginsSurviveMapping() {
        val week = read(raw.replace("39600", "37800")
            .replace("\"origin\":\"WEB\",\"projectCode\":\"TDA1\"", "\"origin\":\"ANDROID\",\"projectCode\":\"TDA1\""))
        assertTrue(week.owner.recordsTimes)
        val entries = week.days.last().entries
        assertEquals(ActivityOrigin.ANDROID, entries.single { it.start == 600 }.origin)
        assertEquals(ActivityOrigin.WEB, entries.single { it.start == 630 }.origin)
        assertEquals(4, entries.map { it.id }.distinct().size)
    }

    @Test fun rejectEntireResponse() {
        for (input in listOf(sample("seb"), sample("andi"),
            raw.replace("recordsTimes\":true", "recordsTimes\":false"),
            raw.replace("14400", "null"),
            raw.replace("\"WEB\"", "\"INVALID\""),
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
