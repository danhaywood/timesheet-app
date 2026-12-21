import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.node.ArrayNode
import com.fasterxml.jackson.databind.node.ObjectNode
import com.networknt.schema.JsonSchemaFactory
import com.networknt.schema.SpecVersion
import java.time.DayOfWeek
import java.time.LocalDate
import java.util.Locale

fun resource(name: String): ObjectNode =
    json.readTree(WeekScope::class.java.getResourceAsStream("/$name.json")!!) as ObjectNode

val JsonNode.uuid: String get() = required("id").asText()
fun JsonNode.rows(field: String) = required(field) as ArrayNode
fun ArrayNode.row(index: Int) = required(index) as ObjectNode
val ObjectNode.sunday get() = rows("days").row(6)
val ObjectNode.activities get() = rows("activities")

private val weekSchema = JsonSchemaFactory.getInstance(SpecVersion.VersionFlag.V202012)
    .getSchema(resource("week-v2.schema"))

fun numberKey(raw: String): String = raw.trim().uppercase(Locale.ROOT).also {
    require(it.length in 1..255)
}

fun enteredNumber(raw: String, prefix: String?): String {
    val code = numberKey(raw)
    return if (prefix != null && code.all { it in '0'..'9' } && !code.startsWith(prefix))
        numberKey(prefix + code) else code
}

fun ready(activity: JsonNode, client: JsonNode): Boolean {
    if (client["ticketPolicy"].asText() == "OPTIONAL") return true
    val links = activity.rows("links")
    return links.all { it["allocatedSeconds"].isIntegralNumber } &&
        links.sumOf { it["allocatedSeconds"].bigIntegerValue() } == activity["durationSeconds"].bigIntegerValue()
}

// The caller supplies the access scope independently of the response being checked.
data class WeekScope(
    val ownerId: String,
    val clientIds: Set<String>,
    val step: Long,
    val expectedActivities: Set<String>
) {
    fun validate(week: ObjectNode) {
        val errors = weekSchema.validate(week)
        require(errors.isEmpty()) { errors.joinToString() }
        val owner = week["owner"]
        require(owner.uuid == ownerId && owner["incrementSeconds"].bigIntegerValue().longValueExact() == step)
        require(!owner["wholeMinutes"].asBoolean() || step == 60L)
        val seen = mutableSetOf(ownerId)
        fun register(record: JsonNode) {
            require(seen.add(record.uuid)) { "Duplicate UUID ${record.uuid}" }
        }
        fun index(field: String) = week.rows(field).onEach(::register).associateBy { it.uuid }
        val clients = index("clients")
        require(clients.keys == clientIds)
        for (client in clients.values) {
            val prefix = client["ticketPrefix"]
            require(prefix.isNull || prefix.asText() == numberKey(prefix.asText()) && prefix.asText().length <= 254)
        }
        val projects = index("projects")
        val tickets = index("tickets")
        for (row in projects.values + tickets.values) require(row["clientId"].asText() in clients)
        for (catalogue in listOf(clients, projects))
            require(catalogue.values.map { key(it["name"].asText()) }.distinct().size == catalogue.size)
        val numbers = mutableSetOf<Pair<String,String>>()
        for (ticket in tickets.values) {
            val number = ticket["number"].asText()
            require(number == numberKey(number) && numbers.add(ticket["clientId"].asText() to number))
        }
        val returned = week.rows("days").flatMap { it.rows("activities") }.map { it.uuid }
        require(returned.toSet() == expectedActivities) { "Missing or foreign booking" }
        val monday = LocalDate.parse(week["days"][0]["date"].asText())
        require(monday.dayOfWeek == DayOfWeek.MONDAY)
        week.rows("days").forEachIndexed { offset, day ->
            require(day["date"].asText() == monday.plusDays(offset.toLong()).toString())
            if (!day["id"].isNull) register(day)
            var end = 0L
            for (activity in day.rows("activities").sortedBy { it["startSecond"].asLong() }) {
                register(activity)
                val project = requireNotNull(projects[activity["projectId"].asText()])
                val client = clients.getValue(project["clientId"].asText())
                val duration = activity["durationSeconds"].bigIntegerValue().longValueExact()
                require(duration % step == 0L)
                if (!activity["startSecond"].isNull) {
                    val start = activity["startSecond"].asLong()
                    require(start % step == 0L && start >= end && duration <= 86400 - start)
                    end = start + duration
                }
                val linked = mutableSetOf<String>()
                for (link in activity.rows("links")) {
                    register(link)
                    val ticket = requireNotNull(tickets[link["ticketId"].asText()])
                    require(ticket["clientId"] == client["id"] && linked.add(ticket.uuid))
                    val amount = link["allocatedSeconds"]
                    require(amount.isNull || amount.bigIntegerValue().longValueExact() % step == 0L)
                }
                require(activity["ready"].asBoolean() == ready(activity, client))
            }
        }
    }
}

val mobile = WeekScope(dan, setOf(dsp, id(10), id(32)), 900, setOf(first, second, id(11), id(12)))
val andiScope = WeekScope(id(40), setOf(id(10)), 60, setOf(id(41)))
val sebScope = WeekScope(id(50), setOf(dsp), 1800, setOf(id(51)))
