import com.fasterxml.jackson.databind.node.ObjectNode
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.math.BigDecimal

class WeekV2Test {
    private fun reject(mutate: ObjectNode.() -> Unit) {
        val week = resource("dan").apply(mutate)
        assertThrows<IllegalArgumentException> { mobile.validate(week) }
    }

    @Test fun scopeAndShape() {
        val week = resource("dan")
        mobile.validate(week)
        check(week.rows("days").take(6).all { it["id"].isNull && it["revision"].asLong() == 0L &&
            it.rows("activities").isEmpty })
        check(week == resource("dan"))
        assertThrows<IllegalArgumentException> { mobile.validate(resource("seb")) }
        reject { sunday.activities.add(resource("seb").sunday.activities.row(0)) }
        reject { sunday.activities.remove(3) }
        reject { put("schemaVersion", 3) }
        reject { rows("days").remove(0) }
        reject { rows("days").row(1).put("date", "2026-12-14") }
        reject { rows("days").row(0).put("revision", 1) }
        reject { sunday.put("revision", -1) }
        reject { sunday.activities.row(0).put("archived", true) }
        reject { sunday.activities.row(0).put("projectId", id(999)) }
        reject { rows("clients").row(2).put("id", id(999)) }
        reject { rows("projects").row(0).put("clientId", id(999)) }
        reject { rows("tickets").row(0).put("id", "bad-id") }
        reject { sunday.activities.row(0).put("id", second) }
        reject { sunday.activities.row(0).rows("links").row(0).put("ticketId", id(36)) }
    }

    @Test fun timeRules() {
        val andi = resource("andi")
        andiScope.validate(andi)
        val timed = andi.sunday.activities.row(0)
        check(timed["startSecond"].asInt() == 32460 && timed["durationSeconds"].asInt() == 1680)
        val seb = resource("seb")
        sebScope.validate(seb)
        val unscheduled = seb.sunday.activities.row(0)
        check(unscheduled["startSecond"].isNull && unscheduled["durationSeconds"].asInt() == 1800)
        check(unscheduled.rows("links").row(0)["allocatedSeconds"].isNull)
        reject { sunday.activities.row(1).put("durationSeconds", 1680) }
        reject { sunday.activities.row(1).put("startSecond", 36900) }
        reject { sunday.activities.row(1).put("startSecond", 39601) }
        reject { sunday.activities.row(2).put("durationSeconds", 1800) }
        reject { sunday.activities.row(0).rows("links").row(0).put("allocatedSeconds", 10) }
    }

    @Test fun roundTripDan() {
        val original = resource("example")
        val week = resource("dan")
        val day = week.sunday
        val converted = original.deepCopy()
        fun seconds(row: ObjectNode, field: String) {
            val hours = row.remove("hours")
            if (hours.isNull) row.putNull(field)
            else row.put(field, hours.asText().toBigDecimal().multiply(BigDecimal(3600)).intValueExact())
        }
        fun hours(row: ObjectNode, field: String) {
            val value = row.remove(field)
            if (value.isNull) row.putNull("hours")
            else row.put("hours", value.asText().toBigDecimal().divide(BigDecimal(3600)).setScale(2).toPlainString())
        }
        check(converted["owner"] == week["owner"]["id"] && converted["date"] == day["date"])
        check(converted["revision"] == day["revision"])
        converted.activities.forEach { node ->
            val row = node as ObjectNode
            val authority = day.activities.single { it.uuid == row.uuid }
            row.put("revision", authority["revision"].asInt()).put("ready", authority["ready"].asBoolean())
            row.put("projectId", row.remove("project").asText())
            val start = row.remove("start")
            if (start.isNull) row.putNull("startSecond") else row.put("startSecond", start.asInt() * 60)
            seconds(row, "durationSeconds")
            row.rows("links").forEach {
                val link = it as ObjectNode
                link.put("ticketId", link.remove("ticket").asText())
                seconds(link, "allocatedSeconds")
            }
        }
        check(converted.activities == day.activities)
        mobile.validate(week)
        converted.activities.forEach { node ->
            val row = node as ObjectNode
            row.remove(listOf("ready", "revision"))
            row.put("project", row.remove("projectId").asText())
            val start = row.remove("startSecond")
            require(start.isNull || start.asInt() % 60 == 0)
            if (start.isNull) row.putNull("start") else row.put("start", start.asInt() / 60)
            hours(row, "durationSeconds")
            row.rows("links").forEach {
                val link = it as ObjectNode
                link.put("ticket", link.remove("ticketId").asText())
                hours(link, "allocatedSeconds")
            }
        }
        check(converted == original)
    }

    @Test fun catalogue() {
        val week = resource("dan")
        val old = week.rows("projects").row(3)
        week.sunday.activities.row(1).put("projectId", old.uuid)
        val copy = json.readTree(json.writeValueAsBytes(week)) as ObjectNode
        mobile.validate(copy)
        check(copy == week && !old["active"].asBoolean() && old["aliases"].size() == 2)
        check(copy.rows("projects").none { it["clientId"].asText() == id(32) })
        check(copy.rows("clients").any { it.uuid == id(32) })
        val prefix = copy["clients"][0]["ticketPrefix"].asText()
        check(enteredNumber(" wi#001 ", prefix) == enteredNumber("001", prefix))
        check(enteredNumber("001", prefix) == "WI#001")
        check(numberKey("001") == "001")
        check(copy.rows("tickets").count { it["number"].asText() == "WI#001" } == 2)
        check(copy.rows("tickets").row(1)["number"].asText() == "001")
        assertThrows<IllegalArgumentException> { enteredNumber("1".repeat(253), prefix) }
        reject { rows("tickets").row(1).put("number", "WI#001") }
        reject { rows("tickets").row(1).put("number", "abc") }
        reject { rows("clients").row(0).put("ticketPrefix", " wi# ") }
        reject { rows("clients").row(0).remove("ticketPrefix") }
        reject { rows("projects").row(1).put("name", " tda1 ") }
        val catalogue = Catalogue()
        catalogue.clients[id(99)] = Client(" dsp ")
        val mapping = mutableMapOf<String,String>()
        assertThrows<IllegalArgumentException> {
            catalogue.confirm(mapping, id(70), "DSP", id(71), "TDA1", true)
        }
        check(mapping.isEmpty())
    }
}
