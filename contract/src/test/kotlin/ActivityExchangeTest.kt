import java.io.File
import org.junit.jupiter.api.Test

class ActivityExchangeTest {
    private fun sample(name: String) = json.readTree(File("graphql/samples/activity-$name.json"))

    @Test fun publishedOperationsAndReceipts() {
        val schema = File("graphql/schema.graphqls").readText()
        for (kind in listOf("snapshot","changes","write")) {
            val request = sample("$kind.request")
            val operation = request["operationName"].asText()
            check(request["query"].asText() == File("graphql/$operation.graphql").readText())
            check(operation.replaceFirstChar { it.lowercase() } in schema)
        }
        val snapshot = sample("snapshot.response")
        val page = sample("changes.response")
        val command = json.readTree(sample("write.request")["variables"]["input"].asText())
        val receipt = sample("write.response")
        check(snapshot["cursor"] == page["previous"])
        check(sample("changes.request")["variables"]["cursor"] == page["previous"])
        for (key in listOf("ownerId","datasetId","restoreId")) {
            check(listOf(snapshot,page,command,receipt).all { it.required(key) == command.required(key) })
        }
        check(command["activityId"] == receipt["activityId"])
        check(command["edit"]["operation"] == receipt["operation"])
        check(receipt["status"].asText() == "accepted")
        val day = page["days"].single()
        check(day["revision"] == receipt["revision"])
        val activity = day["entries"].single { it["id"] == receipt["activityId"] }
        check(activity["origin"].asText() == "ANDROID")
        check(day["entries"].any { it["origin"].asText() == "WEB" && it["start"].asInt() < activity["start"].asInt() &&
            it["start"].asInt() + it["seconds"].asInt() > activity["start"].asInt() })
    }
}
