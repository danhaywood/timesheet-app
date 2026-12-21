package timesheet

import kotlinx.datetime.LocalDate
import kotlinx.serialization.json.*
import kotlin.test.*

class ConnectedWeekTest {
    @Test fun periodLinkSelectsTheWeekContainingItsDate() {
        val today = LocalDate(2026, 12, 23)
        assertEquals(LocalDate(2026, 11, 30), initialMonday("2026-12-01", today))
        assertEquals(LocalDate(2026, 12, 21), initialMonday("", today))
        assertEquals(LocalDate(2026, 12, 21), initialMonday("2026-02-31", today))
    }

    private fun sample(step: Int, timed: Boolean, vararg seconds: Int): ConnectedWeek {
        val rows = seconds.mapIndexed { i, s ->
            """{"id":"$i","project":"p","seconds":$s,"start":${if (timed) 21300 else null},"links":[]}"""
        }.joinToString()
        return ConnectedWeek(Json.parseToJsonElement("""{"owner":"o","owners":[{"id":"o","minutes":${step == 60},"step":$step}],
            "projects":[{"id":"p","active":false}],"tickets":[],"days":[{"entries":[$rows]}]}""").jsonObject)
    }

    @Test fun exactTotalsAndDrafts() {
        val andi = sample(60, true, 5280, 4860, 3120, 1680)
        assertEquals("4.15", hours(andi.total))
        assertEquals(andi.total, andi.projectTotal("p"))
        assertEquals("", Draft.open(andi, andi.days.first(), null).project)
        for (week in listOf(sample(60, true, 12900), sample(1800, false, 5400), sample(900, false, 2700))) {
            val row = week.entries.first()
            val draft = Draft.open(week, week.days.first(), row)
            val patch = draft.copy(notes = "Edited").command(week, "id").getValue("patch").jsonObject
            assertEquals(row.seconds, patch.seconds)
            assertFalse("tickets" in patch)
            assertNull(row.text("notes"))
            if (week.minuteRule) assertEquals("09:30", draft.until)
            else assertFails { draft.copy(amount = "0.11").command(week, "id") }
        }
        assertEquals(86400, parseTime("24:00"))
    }

    @Test fun correctAfterConflictOrDiscard() {
        val week = sample(60, true, 12900)
        val day = week.days.single()
        val row = week.entries.single()
        val original = Draft.open(week, day, row)
        val draft = original.copy(notes = "mine")
        val current = JsonObject(day + ("entries" to JsonArray(listOf(JsonObject(row + ("notes" to JsonPrimitive("theirs")))))))
        val conflict = buildJsonObject {
            put("operation", "first")
            put("revision", 2)
            put("status", "conflict")
            put("current", current)
        }
        val reply = buildJsonObject { putJsonObject("data") { put("timesheet_WeeklyEditor__submit", conflict.toString()) } }
        val base = response(reply.toString(), "first").getValue("current").jsonObject
        val latest = base.list("entries").single()
        val corrected = draft.refreshed(week, base)!!.command(week, "second")
        assertEquals("second", corrected.text("operation"))
        assertEquals(current, corrected["base"])
        assertEquals("mine", corrected.getValue("patch").jsonObject.text("notes"))
        assertEquals("theirs", Draft.open(week, base, latest).notes)
        assertEquals(original, Draft.open(week, day, row))
    }

    @Test fun preserveConcurrentLinksAndProtectDirtyDrafts() {
        val week = sample(60, true, 12900)
        fun day(links: String) = Json.parseToJsonElement("""{"entries":[
            {"id":"a","project":"p","start":0,"seconds":60,"links":[$links]},
            {"id":"b","project":"p","start":60,"seconds":60,"links":[]}
        ]}""").jsonObject
        val before = day("""{"ticket":"A"},{"ticket":"D"}""")
        val now = day("""{"ticket":"A"},{"ticket":"C","seconds":60}""")
        val original = Draft.open(week, before, before.list("entries").first())
        assertTrue(original.canMoveBoundary(week))
        assertFalse(original.copy(notes = "unsaved").canMoveBoundary(week))
        val draft = original.copy(tickets = setOf("B","D"))
        assertFalse(draft.canMoveBoundary(week))
        val refreshed = draft.refreshed(week, now)!!
        assertEquals(setOf("B","C"), refreshed.tickets)
        assertEquals("60", refreshed.row!!.list("links").last().text("seconds"))
    }

    @Test fun changingPrefixCannotRewriteOrLoseStagedNumbersOnRefresh() {
        val week = sample(900, false, 2700)
        val project = JsonObject(week.projects.getValue("p") + ("ticketPrefix" to JsonPrimitive("WI#")))
        val fresh = ConnectedWeek(JsonObject(week.data + ("projects" to JsonArray(listOf(project)))))
        val draft = Draft.open(week, week.days.single(), week.entries.single())
        for (number in listOf("001", "1".repeat(253))) {
            val staged = draft.copy(number = number).addNumber(week)
            val refreshed = staged.refreshed(fresh, fresh.days.single())!!
            assertEquals(listOf(number), refreshed.newNumbers)
            assertFailsWith<IllegalArgumentException> { refreshed.command(fresh, "retry") }
        }
    }

    @Test fun prefixLookupCreationAndClientSwitch() {
        val original = sample(900, false, 2700)
        val week = ConnectedWeek(JsonObject(original.data + Json.parseToJsonElement("""
            {"tickets":[{"id":"t","number":"WI#001","client":"a"},{"id":"old","number":"001","client":"a"}],
             "projects":[{"id":"p","client":"a","ticketPrefix":"WI#"},{"id":"q","client":"b"}]}
        """).jsonObject))
        val draft = Draft.open(week, week.days.single(), week.entries.single())
        val found = draft.copy(number = " 001 ").addNumber(week)
        assertEquals(setOf("t"), found.tickets)
        assertEquals(found, draft.copy(number = "wi#001").addNumber(week))
        val staged = found.copy(number = "002").addNumber(week)
        assertEquals(listOf("WI#002"), staged.newNumbers)
        assertEquals(staged, staged.copy(number = "wi#002").addNumber(week))
        assertEquals("001", staged.selectProject(week, "q").copy(number = "001").enteredNumber(week))
        val patch = draft.copy(number = "003").command(week, "op").getValue("patch").jsonObject
        assertEquals("WI#003", patch.list("tickets").single().text("number"))
        assertFails { draft.copy(number = "1".repeat(253)).command(week, "op") }
    }

    @Test fun stageMultipleLabelsAndSubmitOnce() {
        val original = sample(900, false, 2700)
        val week = ConnectedWeek(JsonObject(original.data + Json.parseToJsonElement("""
            {"tickets":[{"id":"t","number":"DEMO-1","client":"a"}],
             "projects":[{"id":"p","client":"a"},{"id":"q","client":"a"},{"id":"r","client":"b"}]}
        """).jsonObject))
        val start = Draft.open(week, week.days.single(), week.entries.single())
        val staged = start.copy(number = " demo-1 ").addNumber(week)
            .copy(number = "T2").addNumber(week).copy(number = "t2").addNumber(week)
            .copy(number = "t3").addNumber(week)
        assertEquals(setOf("t"), staged.tickets)
        assertEquals(listOf("T2", "T3"), staged.newNumbers)
        assertEquals(staged.newNumbers, staged.selectProject(week, "q").newNumbers)
        assertTrue(staged.selectProject(week, "r").newNumbers.isEmpty())
        assertTrue(staged.selectProject(week, "r").tickets.isEmpty())
        val patch = staged.copy(number = "t4").command(week, "save").getValue("patch").jsonObject
        assertEquals(listOf("DEMO-1", "T2", "T3", "T4"), patch.list("tickets").map { it.text("number") })
        val current = JsonObject(start.day + ("entries" to JsonArray(listOf(JsonObject(start.row!! +
            ("links" to Json.parseToJsonElement("""[{"ticket":"t","seconds":900}]""")))))))
        val pending = start.copy(newNumbers = listOf("demo-1", "T2"), number = "T3")
        val refreshed = pending.refreshed(week, current)!!
        assertEquals(setOf("t"), refreshed.tickets)
        assertEquals(listOf("T2"), refreshed.newNumbers)
        assertEquals("T3", refreshed.number)
        val links = refreshed.command(week, "next").getValue("patch").jsonObject.list("tickets")
        assertEquals(listOf("DEMO-1", "T2", "T3"), links.map { it.text("number") })
        assertTrue(start.tickets.isEmpty())
        assertTrue(start.newNumbers.isEmpty())
    }

    @Test fun lateAndPartialResponses() {
        val gate = LoadGate()
        val first = gate.begin()
        val second = gate.begin()
        assertFalse(gate.current(first))
        assertTrue(gate.current(second))
        val body = envelope(SAVE_QUERY, buildJsonObject { put("operation","same") })
        assertEquals(body, envelope(SAVE_QUERY, buildJsonObject { put("operation","same") }))
        assertFails { response("""{"errors":[{}],"data":{}}""", "same") }
        val reply = """{"data":{"timesheet_WeeklyEditor__submit":"{\"operation\":\"same\",\"status\":\"accepted\",\"revision\":2}"}}"""
        assertFails { response(reply, "different") }
        assertFails { response(reply.replace("accepted", "conflict"), "same") }
        assertEquals("accepted", response(reply, "same").text("status"))
    }
}
