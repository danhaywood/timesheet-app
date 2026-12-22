import com.sun.net.httpserver.HttpServer
import graphql.ExecutionInput
import graphql.GraphQL
import graphql.schema.idl.RuntimeWiring
import graphql.schema.idl.SchemaGenerator
import graphql.schema.idl.SchemaParser
import java.net.InetSocketAddress

typealias Fields = Map<String,Any?>

// Isolated one-day fixture. The session is always Dan's.
class TrialServer : AutoCloseable {
    // Compare the same adjacent pair using the original custom adapters' units.
    val day = Day(resource("dan").sunday.activities.filter { it.uuid in setOf(first, second) }.associate { row ->
        row.uuid to Booking(row["projectId"].asText(), row["startSecond"].asInt() / 60,
            row["durationSeconds"].asInt() / 900, row["notes"].asText(),
            row.rows("links").map { Link(it.uuid, it["ticketId"].asText(), it["allocatedSeconds"].asInt() / 900) })
    })
    private val server = HttpServer.create(InetSocketAddress("127.0.0.1",0),0)
    val root get() = "http://127.0.0.1:" + server.address.port + "/trial"

    private fun clients() = day.catalogue.clients.map { (id, client) ->
        mapOf("id" to id, "name" to client.name, "revision" to client.revision, "ticketPrefix" to client.ticketPrefix)
    }

    private fun bookings(requested: String): List<Fields> {
        require(requested == date.toString())
        return day.rows.map { (uuid,b) ->
            mapOf("id" to uuid, "start" to b.start, "hours" to hours(b.ticks),
                "project" to day.catalogue.projects.getValue(b.project).name, "notes" to b.notes,
                "tickets" to b.links.map {
                    mapOf("id" to it.ticketId,"number" to day.catalogue.tickets.getValue(it.ticketId).number)
                })
        }
    }

    private fun detail(uuid: String): Fields {
        val t = day.catalogue.tickets.getValue(uuid)
        return mapOf("title" to t.summary, "description" to t.description)
    }

    private fun move(input: Fields): Fields {
        require(input["date"] == date.toString())
        val result = day.boundary(input["op"] as String, input["base"] as Int,
            input["left"] as String, input["right"] as String, input["minute"] as Int)
        return mapOf("op" to result.op, "status" to result.status, "revision" to result.revision)
    }

    private val graph = run {
        val schema = SchemaParser().parse(javaClass.getResourceAsStream("/trial.graphqls")!!)
        val wiring = RuntimeWiring.newRuntimeWiring()
            .type("Query") { type -> type
                .dataFetcher("clients") { clients() }
                .dataFetcher("day") { bookings(it.getArgument<String>("date")!!) }
                .dataFetcher("ticket") { detail(it.getArgument<String>("id")!!) }
            }
            .type("Mutation") { type -> type
                .dataFetcher("boundary") { move(it.getArgument<Fields>("input")!!) }
            }.build()
        GraphQL.newGraphQL(SchemaGenerator().makeExecutableSchema(schema,wiring)).build()
    }

    @Suppress("UNCHECKED_CAST")
    private fun handle(path: String, query: String?, body: Fields): Any = when {
        path == "/trial/graphql" -> graph.execute(ExecutionInput.newExecutionInput()
            .query(body["query"] as String)
            .variables(body["variables"] as? Map<String,Any> ?: emptyMap()).build()).toSpecification()
        path == "/trial/clients" -> clients()
        path == "/trial/boundary" -> move(body)
        path.startsWith("/trial/tickets/") -> detail(path.substringAfterLast('/'))
        path.startsWith("/trial/days/") -> bookings(path.substringAfterLast('/')).map {
            if (query == "include=notes") it else it - "notes"
        }
        else -> error("Unknown route")
    }

    init {
        server.createContext("/trial/") { exchange ->
            exchange.use {
                val body = if (it.requestMethod == "POST")
                    json.readValue(it.requestBody,object : com.fasterxml.jackson.core.type.TypeReference<Fields>() {})
                else emptyMap()
                val response = handle(it.requestURI.path,it.requestURI.query,body)
                // Faults occur after the shared command has executed.
                val result = when (it.requestHeaders.getFirst("Trial-Fault")) {
                    "drop" -> return@use
                    "partial" -> (response as Map<*,*>).entries.associate { entry -> entry.key.toString() to entry.value } +
                        ("errors" to listOf(mapOf("message" to "partial")))
                    else -> response
                }
                val bytes = json.writeValueAsBytes(result)
                it.responseHeaders.add("Content-Type","application/json")
                it.sendResponseHeaders(200,bytes.size.toLong())
                it.responseBody.write(bytes)
            }
        }
        server.start()
    }
    override fun close() = server.stop(0)
}
