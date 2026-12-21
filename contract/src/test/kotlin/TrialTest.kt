import org.junit.jupiter.api.Test
import com.fasterxml.jackson.databind.JsonNode
import java.io.File
import java.io.IOException
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.Duration

class TrialTest {
    private fun exercise(graph: Boolean): List<JsonNode> = TrialServer().use { server ->
        val name = if (graph) "GraphQL" else "REST"
        val trace = File("target/" + name + ".jsonl")
        trace.writeText("")
        val http = HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1).build()
        val results = mutableListOf<JsonNode>()

        fun request(label: String, path: String, query: String, command: Fields? = null, fault: String = ""): JsonNode? {
            val uri = URI.create(server.root + if (graph) "/graphql" else path)
            val payload = when {
                graph && command != null -> mapOf("query" to query, "variables" to mapOf("input" to command))
                graph -> mapOf("query" to query)
                else -> command
            }
            val bytes = payload?.let { json.writeValueAsBytes(it) } ?: byteArrayOf()
            val req = HttpRequest.newBuilder(uri).timeout(Duration.ofSeconds(5))
            if (fault.isNotEmpty()) req.header("Trial-Fault",fault)
            if (payload != null) req.header("Content-Type","application/json")
                .POST(HttpRequest.BodyPublishers.ofByteArray(bytes))
            val response = try {
                http.send(req.build(),HttpResponse.BodyHandlers.ofByteArray())
            } catch (e: IOException) {
                if (fault != "drop") throw e
                null
            }
            val body = response?.body()
            val tree = body?.let { json.readTree(it) }
            val record = mapOf("step" to label, "path" to uri.rawPath, "query" to uri.rawQuery,
                "request" to payload,"requestBytes" to bytes.size,"response" to tree,"responseBytes" to (body?.size ?: 0))
            trace.appendText(json.writeValueAsString(record) + "\n")
            println("$name $label ${bytes.size} ${body?.size ?: 0}")
            if (tree == null || response?.statusCode() != 200 || tree.has("errors")) return null
            val data = if (graph) tree.required("data").elements().next() else tree
            results.add(data)
            return data
        }

        val clients = request("clients", "/clients", "{clients{id name revision ticketPrefix}}")!!
        check(clients[0]["ticketPrefix"].asText() == "WI#" && clients[1]["ticketPrefix"].isNull)
        val fields = "id project start hours tickets{id number}"
        val summary = request("day","/days/$date","{day(date:\"$date\"){$fields}}")!!
        check(summary.size() == 2 && summary[0]["project"].asText() == "TDA1")
        val tag = summary[0]["tickets"][0]
        check(tag["number"].asText() == "WI#001" && !tag.has("description") && !summary[0].has("notes"))
        val uuid = tag["id"].asText()
        val detail = request("ticket","/tickets/$uuid","{ticket(id:\"$uuid\"){title description}}")!!
        check(detail["description"].asText() == "Review café rota")
        val changed = request("notes","/days/$date?include=notes","{day(date:\"$date\"){$fields notes}}")!!
        check(changed[0]["notes"].asText() == "Design")
        val mutation = "mutation(\$input:Boundary!){boundary(input:\$input){op status revision}}"
        val cmd = mapOf("op" to id(101),"date" to date.toString(),"base" to 0,
            "left" to first,"right" to second,"minute" to 675)
        fun submit(label: String, input: Fields, fault: String = ""): Boolean {
            val r = request(label,"/boundary",mutation,input,fault) ?: return false
            return r.path("status").asText() == "ACK" && r.path("op").asText() == input["op"] &&
                r.path("revision").isIntegralNumber
        }
        check(!submit("lost",cmd,"drop") && server.day.revision == 1)
        check(submit("retry",cmd) && server.day.revision == 1)
        check(server.day.rows[first]!!.end == 675 && server.day.rows[second]!!.start == 675)
        check(!submit("conflict",cmd + ("op" to id(102))))
        check(results.last()["status"].asText() == "CONFLICT" && server.day.revision == 1)
        val next = cmd + mapOf("op" to id(103),"base" to 1,"minute" to 690)
        check(!submit("partial",next,"partial") && server.day.revision == 2)
        check(submit("confirm",next) && server.day.revision == 2)
        http.close()
        results
    }

    @Test fun compare() {
        check(exercise(false) == exercise(true))
    }
}
