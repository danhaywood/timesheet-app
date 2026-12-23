package timesheet.shared

import kotlinx.serialization.json.*
import kotlin.test.*

class DaySaveTest {
    private fun id(n: Int) = "00000000-0000-0000-0000-00000000000$n"
    private val project = ProjectBase(id(3), 2, "TDA1", id(2), "DSP", 1, "#4772E8", true, "WI#")
    private val link = LinkBase(id(8), 4, id(5), 3600)
    private val entry = EntryBase(id(6), 3, project.id, 36000, 3600, "Design", "Ready", listOf(link))
    private val base = DayBase("2026-12-20", id(7), 5, listOf(entry))
    private val command = DayCommand(id(9), id(1), EditKind.CORRECT, base, project, entry.id,
        patch = DayPatch(notes = Field.Set(null)))
    private val save = DaySave(command)

    private fun wire(patch: DayPatch): JsonObject {
        val cmd = command.copy(patch = patch)
        val input = DaySave(cmd).input
        assertEquals(cmd, Json.decodeFromString<DayCommand>(input))
        return Json.parseToJsonElement(input).jsonObject.getValue("patch").jsonObject
    }

    @Test fun transferRetryAndConflict() {
        val destination = entry.copy(id = id(4), links = emptyList(), start = null)
        val move = command.copy(base = base.copy(entries = listOf(entry, destination)), patch = DayPatch(),
            target = project, transfer = LinkTransfer(link.id, destination.id), ticketVersions = mapOf(link.ticket to 2L))
        val sent = DaySave(move)
        val replay = DaySave.restore(sent.input)
        assertEquals(sent.body, replay.body)
        val conflict = buildJsonObject {
            put("status", "conflict")
            put("operation", move.operation)
            put("revision", base.revision)
            put("attempted", Json.parseToJsonElement(sent.input))
            put("current", Json.encodeToJsonElement(base))
            put("message", "Changed")
        }
        val result = replay.decode(buildJsonObject {
            putJsonObject("data") { put("timesheet_WeeklyEditor__submit", conflict.toString()) }
        }.toString())
        assertEquals(move, assertIs<SaveResult.Conflict>(result).attempted)
        assertFalse("target" in save.input || "transfer" in save.input || "ticketVersions" in save.input)
        assertEquals(save.input, DaySave.restore(save.input).input)
    }

    @Test fun patchPresence() {
        assertEquals("""{"notes":null}""", wire(command.patch!!).toString())
        assertEquals("""{"tickets":[]}""", wire(DayPatch(tickets = Field.Set(emptyList()))).toString())
        assertEquals("""{"start":null,"seconds":900}""",
            wire(DayPatch(start = Field.Set(null), seconds = Field.Set(900L))).toString())
        val membership = listOf(TicketInput("WI#001", id(5), 3), TicketInput("WI#002"))
        val tickets = wire(DayPatch(tickets = Field.Set(membership))).getValue("tickets").jsonArray
        assertEquals(JsonPrimitive(3), tickets[0].jsonObject["version"])
        assertEquals("""{"number":"WI#002"}""", tickets[1].toString())
    }

    @Test fun saveSnapshot() {
        val envelope = Json.parseToJsonElement(save.body).jsonObject
        assertEquals("mutation Save(\$input:String!){timesheet_WeeklyEditor__submit(command:\$input)}",
            envelope.getValue("query").jsonPrimitive.content)
        val input = envelope.getValue("variables").jsonObject.getValue("input").jsonPrimitive.content
        val wire = Json.parseToJsonElement(input).jsonObject
        assertEquals(JsonPrimitive("correct"), wire["kind"])
        assertEquals(JsonPrimitive(1), wire.getValue("project").jsonObject["clientVersion"])
        val day = wire.getValue("base").jsonObject
        assertEquals(JsonPrimitive(5), day["revision"])
        val row = day.getValue("entries").jsonArray.single().jsonObject
        assertEquals(JsonPrimitive(3), row["version"])
        val original = row.getValue("links").jsonArray.single().jsonObject
        assertEquals(JsonPrimitive(link.id), original["id"])
        assertEquals(JsonPrimitive(3600), original["seconds"])
        assertEquals(JsonPrimitive(4), original["version"])
    }

    private fun response(result: String) = buildJsonObject {
        putJsonObject("data") { put("timesheet_WeeklyEditor__submit", result) }
    }.toString()

    private val accepted = """{"operation":"${command.operation}","status":"accepted","revision":6}"""

    @Test fun retryAfterRestart() {
        val restored = DaySave.restore(save.input)
        assertEquals(save.body, restored.body)
        assertEquals(SaveResult.Accepted(command.operation, 6), restored.decode(response(accepted)))
        val invalid = accepted.replace("accepted", "invalid").replace("\"revision\":6", "\"revision\":-1,\"message\":\"Bad date\"")
        assertEquals(SaveResult.Invalid(command.operation, "Bad date"), restored.decode(response(invalid)))
    }

    @Test fun conflictKeepsBothSides() {
        val current = base.copy(revision = 6, entries = listOf(entry.copy(notes = "Updated")))
        val result = buildJsonObject {
            put("operation", command.operation)
            put("revision", 6)
            put("status", "conflict")
            put("message", "Activity changed")
            put("attempted", Json.parseToJsonElement(save.input))
            put("current", Json.encodeToJsonElement(current))
        }
        assertEquals(SaveResult.Conflict(command, current, "Activity changed"), save.decode(response(result.toString())))
        assertFails { save.decode(response(JsonObject(result - "attempted").toString())) }
        assertFails { save.decode(response(JsonObject(result - "current").toString())) }
    }

    @Test fun rejectIncompleteOrMismatchedReplies() {
        for (bad in listOf(accepted.replace(command.operation, id(2)), accepted.replace("accepted", "unknown"),
                accepted.replace(":6", ":-1"), accepted.substringBefore(",\"revision") + "}")) {
            assertFails { save.decode(response(bad)) }
        }
        assertFails { save.decode(response(accepted).replaceFirst("{", """{"errors":[{"message":"lost"}],""")) }
        assertFails { save.decode("""{"data":null}""") }
    }
}
