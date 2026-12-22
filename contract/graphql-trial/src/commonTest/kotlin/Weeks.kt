package trial

import com.apollographql.apollo.api.parseResponse
import com.apollographql.apollo.api.json.BufferedSourceJsonReader
import okio.Buffer
import trial.type.Rich__trial_Correction__gqlv_input
import kotlin.test.*

class Weeks {
    private fun decode(name: String, json: String = responses.getValue(name)): TypedWeekQuery.Week {
        val suffix = when (name) { "andi" -> "28"; "seb" -> "32"; else -> "01" }
        val query = TypedWeekQuery("00000000-0000-0000-0000-0000000000$suffix", "2026-12-14")
        val result = query.parseResponse(BufferedSourceJsonReader(Buffer().writeUtf8(json)))
        check(result.exception == null && !result.hasErrors()) { result.toString() }
        val week = requireNotNull(result.data?.simple?.trial_Weeks?.week)
        require(week.owner.id == query.owner)
        requireNotNull(week.clients).requireNoNulls()
        requireNotNull(week.projects).requireNoNulls().forEach { requireNotNull(it.aliases).requireNoNulls() }
        requireNotNull(week.tickets).requireNoNulls()
        val days = requireNotNull(week.days).requireNoNulls()
        require(days.map { it.date } == (14..20).map { "2026-12-$it" })
        for (day in days) {
            val entries = requireNotNull(day.activities).requireNoNulls()
            if (day.id == null) require(day.revision == 0L && entries.isEmpty())
            entries.forEach { requireNotNull(it.links).requireNoNulls() }
        }
        return week
    }

    @Test fun weeklyValues() {
        val dan = decode("dan")
        assertEquals(6, dan.days!!.count { it!!.id == null })
        assertTrue(dan.tickets!!.map { it!!.number }.containsAll(listOf("001", "WI#001")))
        assertEquals(listOf("Old", "Historic"), dan.projects!!.single { it!!.name == "OLD" }!!.aliases!!.map { it!!.value })
        val bookings = dan.days.last()!!.activities!!.requireNoNulls()
        assertTrue(bookings.any { it.startSecond == 85500 && it.durationSeconds == 900 })
        assertEquals(3600, bookings.first().links!!.single()!!.allocatedSeconds)
        val seb = decode("seb").days!!.last()!!.activities!!.single()!!
        assertNull(seb.startSecond)
        assertEquals(1800, seb.durationSeconds)
        assertNull(seb.links!!.single()!!.allocatedSeconds)
        val andi = decode("andi").days!!.flatMap { it!!.activities!! }.single()!!
        assertEquals(32460, andi.startSecond)
        assertEquals(1680, andi.durationSeconds)
    }

    @Test fun exactLong() {
        assertEquals(9007199254740993L, decode("precision").owner.revision)
    }

    @Test fun typedReceipt() {
        val mutation = CorrectMutation(Rich__trial_Correction__gqlv_input())
        val response = mutation.parseResponse(BufferedSourceJsonReader(Buffer().writeUtf8(responses.getValue("correct"))))
        check(response.exception == null && !response.hasErrors())
        val receipt = requireNotNull(response.data?.trial_Weeks__correct)
        assertEquals("00000000-0000-4000-8000-000000000001", receipt.operation?.get)
        assertEquals("accepted", receipt.status?.get)
        assertEquals(3L, receipt.revision?.get)
    }

    @Test fun rejectPartialData() {
        val json = responses.getValue("dan")
        assertFails { decode("dan", json.replaceFirst("\"owner\" :", "\"owner\" : null, \"ignored\" :")) }
        assertFails { decode("dan", json.replaceFirst("\"days\" :", "\"days\" : null, \"ignored\" :")) }
        assertFails { decode("dan", json.replaceFirst("{", """{"errors":[{"message":"partial"}],""")) }
    }
}
