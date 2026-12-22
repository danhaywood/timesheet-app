import java.util.UUID
import java.time.LocalDate

fun id(n: Int) = UUID(0, n.toLong()).toString()
val date = LocalDate.parse("2026-12-20")
val dan = id(1)
val dsp = id(2)
val tda1 = id(3)
val tda2 = id(4)
val ticket = id(5)
val first = id(6)
val second = id(7)

data class Client(val name: String, val itemised: Boolean = false, val revision: Int = 1,
                  val ticketPrefix: String? = null)
data class Project(val name: String, val client: String, val position: Int,
                   val active: Boolean = true, val revision: Int = 1)
data class Ticket(val client: String, val number: String, val summary: String? = null,
                  val description: String? = null, val revision: Int = 1)
fun key(name: String) = name.trim().lowercase().replace(Regex("(?U)\\s+"), " ")

class Catalogue {
    val clients = mutableMapOf(dsp to Client("DSP", true, ticketPrefix = "WI#"), id(10) to Client("ECP"))
    val projects = mutableMapOf(tda1 to Project("TDA1", dsp, 1), tda2 to Project("TDA2", dsp, 2))
    val tickets = mutableMapOf(ticket to Ticket(dsp, "WI#001", "Review", "Review café rota"))
    val palette get() = projects.values.filter { it.active }.sortedBy { it.position }

    fun saveClient(uuid: String, name: String, base: Int = 0, ticketPrefix: String? = clients[uuid]?.ticketPrefix) {
        val old = clients[uuid]
        require((old?.revision ?: 0) == base && name.isNotBlank())
        require(clients.none { (k,v) -> k != uuid && key(v.name) == key(name) })
        val prefix = ticketPrefix?.trim()?.uppercase()?.ifEmpty { null }
        require(prefix == null || prefix.length < 255)
        clients[uuid] = Client(name, old?.itemised ?: false, base + 1, prefix)
    }

    fun saveProject(uuid: String, value: Project, base: Int = 0) {
        val old = projects[uuid]
        require((old?.revision ?: 0) == base && value.name.isNotBlank())
        require(value.client in clients && (old == null || value.client == old.client))
        require(projects.none { (k,v) -> k != uuid && key(v.name) == key(value.name) })
        projects[uuid] = value.copy(revision = base + 1)
    }

    fun canonical(uuid: String, client: String, number: String, title: String? = null): String {
        require(client in clients && number.isNotBlank())
        val code = numberKey(number)
        val matches = tickets.filterValues { it.client == client && numberKey(it.number) == code }
        require(matches.size <= 1) { "Resolve ticket IDs " + matches.keys }
        matches.entries.singleOrNull()?.let { (k,t) ->
            require(title == null || title == t.summary)
            return k
        }
        require(uuid !in tickets)
        tickets[uuid] = Ticket(client, code, title)
        return uuid
    }

    fun describe(uuid: String, base: Int, title: String?, description: String?) {
        val old = tickets.getValue(uuid)
        require(old.revision == base)
        tickets[uuid] = old.copy(summary = title, description = description, revision = base + 1)
    }

    // Persist these aliases locally before issuing any dependent operations.
    fun confirm(mapping: MutableMap<String,String>, clientId: String, clientName: String,
                projectId: String, projectName: String, confirmed: Boolean) {
        val client = clients.filterValues { key(it.name) == key(clientName) }.keys.single()
        val project = projects.filterValues { key(it.name) == key(projectName) }.keys.single()
        require(confirmed && projects.getValue(project).client == client)
        require(mapping.getOrDefault(clientId, client) == client && mapping.getOrDefault(projectId, project) == project)
        mapping[clientId] = client
        mapping[projectId] = project
    }
}

// Exact quarter-hour ticks for Dan. No floating point arithmetic.
fun hours(ticks: Int) = (ticks.toBigDecimal() * "0.25".toBigDecimal()).toPlainString()
data class Link(val uuid: String, val ticketId: String, val ticks: Int? = null, val revision: Int = 1)
data class Booking(val project: String, val start: Int?, val ticks: Int,
                   val notes: String? = null, val links: List<Link> = emptyList()) {
    val end get() = start?.plus(ticks * 15)
    fun ready(c: Catalogue) = !c.clients.getValue(c.projects.getValue(project).client).itemised ||
        (links.all { (it.ticks ?: 0) > 0 } && links.sumOf { it.ticks!!.toLong() } == ticks.toLong())

    fun patch(notes: String?, membership: List<Link>? = null): Booking {
        val retained = membership?.map { proposed ->
            val old = links.find { it.ticketId == proposed.ticketId }
            require(old == null || old.uuid == proposed.uuid)
            old ?: Link(proposed.uuid, proposed.ticketId)
        }
        return copy(notes = notes, links = retained ?: links)
    }
}

typealias Rows = Map<String,Booking>
fun fixture(): Rows = mapOf(
    first to Booking(tda1, 600, 4, "Design", listOf(Link(id(8), ticket, 4))),
    second to Booking(tda2, 660, 4, "Build")
)

data class Edit(val op: String, val base: Int, val changes: Map<String,Booking?>)
data class Outcome(val op: String, val status: String, val revision: Int,
                   val attempted: Edit? = null, val base: Rows? = null, val current: Rows? = null)

class Day(private val initial: Rows = fixture(), val catalogue: Catalogue = Catalogue()) {
    private val history = mutableListOf(initial)
    private val receipts = mutableMapOf<String,Pair<Edit,Outcome>>()
    val revision get() = history.lastIndex
    val rows get() = history.last()

    private fun valid(candidate: Rows): Boolean {
        val links = mutableSetOf<String>()
        var end = 0
        for (b in candidate.values.sortedBy { it.start }) {
            val project = catalogue.projects[b.project] ?: return false
            if (b.ticks <= 0) return false
            if (b.start != null) {
                if (b.start < end || b.start % 15 != 0 || b.start + 15L * b.ticks > 1440) return false
                end = b.end!!
            }
            if (b.links.distinctBy { it.ticketId }.size != b.links.size) return false
            for (link in b.links) {
                if (!links.add(link.uuid) || catalogue.tickets[link.ticketId]?.client != project.client) return false
                if (link.ticks != null && link.ticks <= 0) return false
            }
        }
        return true
    }

    @Synchronized fun apply(edit: Edit, owner: String = dan): Outcome {
        require(owner == dan)
        receipts[edit.op]?.let { (request, receipt) ->
            require(request == edit)
            return receipt
        }
        val base = history[edit.base]
        val next = rows.toMutableMap()
        for ((uuid, value) in edit.changes) {
            if (value == null) next.remove(uuid) else next[uuid] = value
        }
        if (edit.changes.isEmpty() || edit.changes.keys.any { rows[it] != base[it] } || !valid(next))
            return Outcome(edit.op, "CONFLICT", revision, edit, base, rows).also {
                receipts[edit.op] = edit to it
            }
        history.add(next)
        return Outcome(edit.op, "ACK", revision).also { receipts[edit.op] = edit to it }
    }

    @Synchronized fun boundary(op: String, base: Int, left: String, right: String, minute: Int): Outcome {
        val a = history[base].getValue(left)
        val b = history[base].getValue(right)
        require(a.end != null && a.end == b.start && minute in 0..1440 && minute % 15 == 0)
        return apply(Edit(op, base, mapOf(
            left to a.copy(ticks = (minute - a.start!!) / 15),
            right to b.copy(start = minute, ticks = (b.end!! - minute) / 15)
        )))
    }

    fun move(op: String, base: Int, from: String, to: String, uuid: String): Outcome {
        require(from != to)
        val a = history[base].getValue(from)
        val b = history[base].getValue(to)
        val link = a.links.single { it.uuid == uuid }
        return apply(Edit(op, base, mapOf(
            from to a.copy(links = a.links - link), to to b.copy(links = b.links + link)
        )))
    }
}
