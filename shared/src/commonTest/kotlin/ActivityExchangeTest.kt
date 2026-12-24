package timesheet.shared

import kotlinx.serialization.json.*
import kotlin.test.*

class ActivityExchangeTest {
    private fun sample(name: String) = samples.getValue("activity-$name.response.json")
    private val input = Json.parseToJsonElement(samples.getValue("activity-write.request.json")).jsonObject
        .getValue("variables").jsonObject.getValue("input").jsonPrimitive.content
    private val cmd = Json.decodeFromString<ActivityCommand>(input)
    private val identity = CatalogueIdentity("https://test.example",cmd.ownerId,cmd.datasetId,cmd.restoreId)
    private fun response(name: String, text: String) = buildJsonObject {
        putJsonObject("data") {
            if (name == "write") put("timesheet_WeeklyEditor__applyActivityChange",text)
            else putJsonObject("simple") {
                putJsonObject("timesheet_WeeklyEditor") {
                    put(if (name == "snapshot") "myActivitySnapshot" else "myActivityChanges",text)
                }
            }
        }
    }.toString().encodeToByteArray()

    @Test fun onlyCompleteScopedPagesAdvance() {
        val read = ActivityRead(identity)
        val snapshot = sample("snapshot")
        val page = read.decode(response("snapshot",snapshot))
        assertFalse(page.writable)
        val changes = ActivityRead(identity,page.cursor)
        val next = changes.decode(response("changes",sample("changes")))
        assertTrue(next.writable)
        assertEquals("ANDROID",next.days.single().entries.single { it.id == cmd.activityId }.origin)
        assertFails { changes.decode(response("changes",sample("changes").replace(page.cursor,cmd.ownerId))) }
        assertFails { read.decode(response("snapshot",snapshot.replace(cmd.restoreId,cmd.ownerId))) }
        assertFails { read.decode(response("snapshot",snapshot.replace("\"days\"","\"missing\""))) }
        assertFails { read.decode(response("snapshot",snapshot.replace("WI#001",""))) }
        assertFails { changes.decode("""{"data":null,"errors":[{"message":"expired"}]}""".encodeToByteArray()) }
    }

    @Test fun replayAndIncompleteReceipts() {
        val write = ActivityWrite.restore(input)
        assertEquals(ActivityWrite(cmd).body(),write.body())
        val receipt = sample("write")
        assertTrue(write.decode(response("write",receipt)).accepted)
        assertFalse(write.decode(response("write",receipt.replace("accepted","conflict"))).accepted)
        assertFails { write.decode(response("write",receipt.replace(cmd.edit.operation,cmd.ownerId))) }
        assertFails { write.decode(response("write",receipt.replace("\"current\"","\"missing\""))) }
        assertFails { write.decode(response("write",receipt.replace(cmd.restoreId,cmd.ownerId))) }
    }

    @Test fun requireBothProjectsAndOriginalMembershipBeforeFreezing() {
        val receipt = Json.decodeFromString<ActivityReceipt>(sample("write"))
        val left = receipt.current.entries.single { it.notes == "Design" }
        val right = receipt.current.entries.single { it.notes == "Build" }
        val boundary = cmd.edit.copy(kind=EditKind.BOUNDARY, activity=left.id, right=right.id,
            boundary=38700, patch=null, base=receipt.current)
        val refs = cmd.generations + mapOf("P/TDA2" to right.id, "T/WI#001" to left.id)
        assertFails { cmd.copy(activityId=left.id, edit=boundary, generations=refs) }
        val guarded = boundary.copy(target=boundary.project.copy(id=right.project))
        assertFails { cmd.copy(activityId=left.id, edit=guarded, generations=refs) }
        cmd.copy(activityId=left.id, edit=guarded.copy(ticketVersions=mapOf("WI#001" to 1L)), generations=refs)
    }

    @Test fun membershipOmittedClearedAndNull() {
        val omitted = input.replace(",\"ticketNumbers\":[]","")
        assertEquals(Field.Unchanged,Json.decodeFromString<ActivityCommand>(omitted).edit.patch!!.ticketNumbers)
        assertEquals(Field.Set(emptyList<String>()),cmd.edit.patch!!.ticketNumbers)
        assertFails { ActivityWrite.restore(input.replace("\"ticketNumbers\":[]","\"ticketNumbers\":null")) }
    }
}
