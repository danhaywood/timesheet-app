import java.io.File
import java.util.UUID
import org.junit.jupiter.api.Test

class LegacyIdentityTest {
    private val source = json.readTree(File("identity/legacy.json"))

    @Test fun historicalBookingsAndPeriod() {
        val period = source.required("period")
        check(period.uuid == source.required("preview").required("periodId").asText())
        check(period["clientId"] == source["client"]["id"])
        val projects = source.rows("projects").associateBy { it.uuid }
        val tickets = source.rows("tickets").map { it.uuid }.toSet()
        val days = source.rows("days")
        val timed = days[0].rows("entries").single()
        check(timed["start"].asInt() == 36000 && timed["seconds"].asInt() == 3600)
        val split = days[1].rows("entries").single()
        check(split["start"].isNull && !projects.getValue(split["project"].asText())["active"].asBoolean())
        check(split.rows("links").map { it["seconds"].asInt() } == listOf(7200, 21600))
        for (day in days) {
            check(day["date"].asText() in period["startDate"].asText()..period["endDate"].asText())
            for (entry in day.rows("entries")) {
                check(entry["project"].asText() in projects)
                check(entry.rows("links").all { it["ticket"].asText() in tickets })
                check(entry.rows("links").sumOf { it["seconds"].asInt() } == entry["seconds"].asInt())
            }
        }
    }

    @Test fun frozenReceiptAndOrderedPendingEdits() {
        val receipt = source.required("receipt")
        val request = json.readTree(receipt["requestBody"].asText())
        val response = json.readTree(receipt["responseBody"].asText())
        check(receipt["receiptKey"].asText() == request["owner"].asText() + "/" + request["operation"].asText())
        check(response["operation"] == request["operation"] && response["status"].asText() == "accepted")
        val pending = source.rows("pending")
        check(pending.map { UUID.fromString(it["operation"].asText()) }.distinct().size == 2)
        check(pending.map { it["delivery"].asText() } == listOf("Sent", "Waiting"))
        check(pending[0]["replacement"] == pending[1]["original"])
        check(source.rows("undo").single() == pending[1]["original"])
        val key = "entry/" + request["activity"].asText()
        check(json.readTree(pending[0]["original"].asText()).required(key)["description"] == request["patch"]["notes"])
    }
}
