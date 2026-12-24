import com.fasterxml.jackson.databind.node.ObjectNode
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

class WeekTest {
    private fun reject(mutate: ObjectNode.() -> Unit) {
        val week = resource("dan").apply(mutate)
        assertThrows<IllegalArgumentException> { mobile.validate(week) }
    }

    @Test fun scopeAndShape() {
        val week = resource("dan")
        mobile.validate(week)
        check(week.rows("days").take(6).all { !it["persisted"].asBoolean() && it["revision"].asLong() == 0L &&
            it.rows("activities").isEmpty })
        check(week == resource("dan"))
        assertThrows<IllegalArgumentException> { mobile.validate(resource("seb")) }
        reject { sunday.activities.add(resource("seb").sunday.activities.row(0)) }
        reject { sunday.activities.remove(3) }
        reject { put("schemaVersion", 2) }
        reject { put("version", 1) }
        reject { rows("days").remove(0) }
        reject { rows("days").row(1).put("date", "2026-12-14") }
        reject { rows("days").row(0).put("revision", 1) }
        reject { sunday.put("revision", -1) }
        reject { sunday.activities.row(0).put("archived", true) }
        reject { sunday.activities.row(0).put("projectCode", id(999)) }
        reject { rows("clients").row(2).put("id", id(999)) }
        reject { rows("projects").row(0).put("clientCode", id(999)) }
        reject { rows("tickets").row(0).put("id", "bad-id") }
        reject { sunday.activities.row(0).put("id", second) }
        reject { sunday.activities.row(0).putArray("ticketNumbers").add("PF-001") }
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
        check(unscheduled["ready"].asBoolean())
        reject { sunday.activities.row(1).put("durationSeconds", 1680) }
        mobile.validate(resource("dan").apply { sunday.activities.row(2).put("startSecond", 37800) })
        reject { sunday.activities.row(1).putNull("startSecond") }
        reject { sunday.activities.row(1).put("origin", "OTHER") }
        reject { sunday.activities.row(1).put("startSecond", 39601) }
        reject { sunday.activities.row(3).put("durationSeconds", 1800) }
        reject { sunday.activities.row(1).rows("ticketNumbers").add("WI#001") }
    }

    @Test fun roundTripDan() {
        val week = resource("dan")
        val copy = json.readTree(json.writeValueAsBytes(week)) as ObjectNode
        mobile.validate(copy)
        check(copy == week)
        val late = copy.sunday.activities.row(3)
        check(late["startSecond"].asInt() == 85500 && late["durationSeconds"].asInt() == 900)
        val early = copy.sunday.activities.row(0)
        check(early["startSecond"].asInt() == 14400 && early["durationSeconds"].asInt() == 2700)
        check(copy.sunday.activities.row(1).rows("ticketNumbers").single().asText() == "WI#001")
    }

    @Test fun catalogue() {
        val week = resource("dan")
        val old = week.rows("projects").row(3)
        week.sunday.activities.row(1).put("projectCode", old["projectCode"].asText())
        val copy = json.readTree(json.writeValueAsBytes(week)) as ObjectNode
        mobile.validate(copy)
        check(copy == week && !old["active"].asBoolean() && old["aliases"].size() == 2)
        check(copy.rows("projects").none { it["clientCode"].asText() == "UNUSED" })
        check(copy.rows("clients").any { it["clientCode"].asText() == "UNUSED" })
        val prefix = copy["clients"][0]["ticketPrefix"].asText()
        check(enteredNumber(" wi#001 ", prefix) == enteredNumber("001", prefix))
        check(enteredNumber("001", prefix) == "WI#001")
        check(numberKey("001") == "001")
        check(copy.rows("tickets").count { it["ticketNumber"].asText() == "WI#001" } == 1)
        check(copy.rows("tickets").row(1)["ticketNumber"].asText() == "001")
        assertThrows<IllegalArgumentException> { enteredNumber("1".repeat(253), prefix) }
        reject { rows("tickets").row(1).put("ticketNumber", "WI#001") }
        reject { rows("tickets").row(1).put("ticketNumber", "abc") }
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
