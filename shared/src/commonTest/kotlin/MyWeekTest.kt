package timesheet.shared

import kotlin.test.*

class MyWeekTest {
    private val monday = "2026-12-14"
    private val mobile = MyWeekRequest(monday)
    private val body = samples.getValue("mobile.response.json")
    private val bytes = body.encodeToByteArray()

    @Test fun firstAndSubsequentReads() {
        val first = mobile.decode(bytes)
        assertEquals("Dan", first.owner.name)
        assertEquals(first, WeekRequest(first.owner.id, monday).decode(bytes))
        val bound = MyWeekRequest(monday, first.owner.id)
        assertEquals(first, bound.decode(bytes))
        assertEquals(mobile.body(), bound.body())
        assertFails { bound.decode(samples.getValue("seb.response.json").encodeToByteArray()) }
    }

    @Test fun fullAndEmptyCatalogue() {
        val week = mobile.decode(bytes)
        assertEquals(setOf("DSP", "ECP", "UNUSED", "EXCLUDED"), week.clients!!.map { it!!.clientCode }.toSet())
        assertEquals(setOf("TDA1", "TDA2", "BA-CM", "OLD", "EXCLUDED"), week.projects!!.map { it!!.projectCode }.toSet())
        assertEquals(setOf("WI#001", "001", "PF-001", "PRIVATE"), week.tickets!!.map { it!!.ticketNumber }.toSet())
        assertEquals(4, week.days!!.sumOf { it!!.activities!!.size })
        val empty = MyWeekRequest(monday, week.owner.id)
            .decode(samples.getValue("mobile-empty.response.json").encodeToByteArray())
        assertTrue(empty.clients!!.isEmpty() && empty.projects!!.isEmpty() && empty.tickets!!.isEmpty())
        assertEquals(7, empty.days!!.size)
        assertTrue(empty.days!!.all { it!!.activities!!.isEmpty() })
    }

    @Test fun precisionAndMembership() {
        val edited = body.replaceFirst("\"revision\":1", "\"revision\":9007199254740993")
            .replaceFirst(""""ready":true,"ticketNumbers":[{"value":"WI#001"}]""",
                """"ready":false,"ticketNumbers":[{"value":"WI#001"},{"value":"001"}]""")
        val week = mobile.decode(edited.encodeToByteArray())
        assertEquals(9007199254740993L, week.owner.revision)
        val activity = week.days!!.last()!!.activities!!.first { it!!.startSecond == 36000 }!!
        assertEquals(listOf("WI#001", "001"), activity.numbers)
        assertEquals(3600L, activity.durationSeconds)
    }

    @Test fun rejectPartialOrUnexpectedData() {
        assertFails { MyWeekRequest("2026-12-15") }
        assertFails { MyWeekRequest("2026-12-07").decode(bytes) }
        for (invalid in listOf(body.replaceFirst("{", """{"errors":[{"message":"partial"}],"""),
            body.replaceFirst("\"active\":true", "\"active\":false"),
            body.replaceFirst("\"notes\":null", "\"omitted\":null"),
            body.replaceFirst("\"projectCode\":\"TDA1\"", "\"projectCode\":\"UNKNOWN\"")))
            assertFails { mobile.decode(invalid.encodeToByteArray()) }
    }
}
