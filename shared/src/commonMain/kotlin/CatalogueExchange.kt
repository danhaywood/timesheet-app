package timesheet.shared

import com.apollographql.apollo.api.Operation
import com.apollographql.apollo.api.json.BufferedSourceJsonReader
import com.apollographql.apollo.api.parseResponse
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.*
import okio.Buffer
import timesheet.shared.graphql.ApplyCatalogueChangeMutation
import timesheet.shared.graphql.MyCatalogueQuery

internal fun <D : Operation.Data> Operation<D>.checked(bytes: ByteArray): D {
    val response = parseResponse(BufferedSourceJsonReader(Buffer().write(bytes)))
    require(response.exception == null && !response.hasErrors())
    return requireNotNull(response.data)
}

private fun validKey(kind: String, key: String): Boolean =
    key.isNotBlank() && key == key.trim().uppercase() && when (kind) {
        "CLIENT", "PROJECT" -> key.length <= 100 && key == key.replace(Regex("\\s+"), " ")
        "TICKET" -> key.length <= 255 && ',' !in key
        else -> false
    }

object MyCatalogueRequest {
    private val query = MyCatalogueQuery()
    fun body() = query.requestBody()

    fun decode(bytes: ByteArray): MyCatalogueQuery.MyCatalogue {
        val data = requireNotNull(query.checked(bytes).simple?.timesheet_WeeklyEditor?.myCatalogue)
        require(data.complete && data.scope == "ALL_CATALOGUE")
        require(listOf(data.ownerId, data.datasetId, data.restoreId).all(uuid::matches))
        // Apollo represents a missing nullable selection as null. A missing field cannot clear local data.
        val raw = Json.parseToJsonElement(bytes.decodeToString(throwOnInvalidSequence = true)).jsonObject
            .getValue("data").jsonObject.getValue("simple").jsonObject
            .getValue("timesheet_WeeklyEditor").jsonObject.getValue("myCatalogue").jsonObject
        fun selected(rows: String, vararg fields: String) {
            for (row in raw.getValue(rows).jsonArray) {
                require(fields.all { it in row.jsonObject })
                if (rows != "deletions") {
                    val revision = row.jsonObject.getValue("revision").jsonPrimitive
                    require(!revision.isString && revision.long >= 0)
                }
            }
        }
        selected("clients", "ticketPrefix")
        selected("projects", "description")
        selected("tickets", "summary", "description")
        selected("deletions", "clientCode")
        val generations = mutableSetOf<String>()
        val live = mutableSetOf<Pair<String,String>>()
        fun register(kind: String, key: String, generation: String, deleted: Boolean = false) {
            require(validKey(kind, key) && uuid.matches(generation) && generations.add(generation))
            require(deleted || live.add(kind to key))
        }
        val clients = requireNotNull(data.clients).requireNoNulls()
        val codes = clients.map { it.clientCode }.toSet()
        for (c in clients) {
            register("CLIENT", c.clientCode, c.generation)
            require(c.name.isNotBlank() && c.ticketPolicy in setOf("OPTIONAL", "ITEMISED"))
            c.ticketPrefix?.let { require(validKey("TICKET", it) && it.length <= 254) }
        }
        for (p in requireNotNull(data.projects).requireNoNulls()) {
            register("PROJECT", p.projectCode, p.generation)
            require(p.clientCode in codes && p.name.isNotBlank() && p.palettePosition >= 0)
            require(Regex("#[0-9a-fA-F]{6}").matches(p.colour))
            val aliases = requireNotNull(p.aliases).requireNoNulls().map { it.value }
            require(aliases.none { it.isBlank() || ',' in it } && aliases.distinct().size == aliases.size)
        }
        for (t in requireNotNull(data.tickets).requireNoNulls()) {
            register("TICKET", t.ticketNumber, t.generation)
            require(t.clientCode in codes)
        }
        for (d in requireNotNull(data.deletions).requireNoNulls()) {
            register(d.kind, d.key, d.generation, deleted = true)
            require(if (d.kind == "CLIENT") d.clientCode == null else validKey("CLIENT", d.clientCode.orEmpty()))
        }
        return data
    }
}

@Serializable
data class CatalogueParent(val clientCode: String, val generation: String, val revision: Long)

@Serializable
data class CatalogueCommand(
    val datasetId: String, val restoreId: String, val ownerId: String, val operation: String,
    val kind: String, val action: String, val key: String, val generation: String?, val revision: Long?,
    val parent: CatalogueParent?, val values: JsonObject?
) {
    init {
        require(listOf(datasetId, restoreId, ownerId, operation).all(uuid::matches))
        require(validKey(kind, key) && action in setOf("CREATE", "UPDATE", "DELETE"))
        require(generation == null || uuid.matches(generation))
        if (action == "CREATE") require(revision == null)
        else require(generation != null && revision != null && revision >= 0)
        require((kind == "CLIENT") == (parent == null))
        parent?.let { require(validKey("CLIENT", it.clientCode) && uuid.matches(it.generation) && it.revision >= 0) }
        require((action == "DELETE") == (values == null))
        values?.let {
            val fields = when (kind) {
                "CLIENT" -> setOf("name", "included", "ticketPolicy", "ticketPrefix")
                "PROJECT" -> setOf("name", "description", "aliases", "colour", "palettePosition", "active")
                else -> setOf("summary", "description")
            }
            require(it.keys == fields)
            for ((field, value) in it) when (field) {
                "included", "active" -> require(!value.jsonPrimitive.isString && value.jsonPrimitive.booleanOrNull != null)
                "palettePosition" -> require(!value.jsonPrimitive.isString && value.jsonPrimitive.int >= 0)
                "aliases" -> require(value.jsonArray.all { alias -> alias.jsonPrimitive.isString })
                "summary", "description", "ticketPrefix" -> require(value == JsonNull || value.jsonPrimitive.isString)
                else -> require(value.jsonPrimitive.isString)
            }
        }
    }
}

@Serializable
data class CatalogueReceipt(
    val operation: String, val ownerId: String, val datasetId: String, val restoreId: String,
    val kind: String, val key: String, val action: String, val status: String, val generation: String?,
    val revision: Long?, val reason: String?
) {
    val accepted get() = status == "ACCEPTED"
}

class CatalogueWriteRequest(private val command: CatalogueCommand) {
    private val mutation = ApplyCatalogueChangeMutation(Json.encodeToString(command))
    fun body() = mutation.requestBody()

    fun decode(bytes: ByteArray): CatalogueReceipt {
        val scalar = requireNotNull(mutation.checked(bytes).timesheet_WeeklyEditor__applyCatalogueChange)
        val r = Json.decodeFromString<CatalogueReceipt>(scalar)
        require(Json.parseToJsonElement(scalar) == Json.encodeToJsonElement(r))
        require(r.operation == command.operation && r.ownerId == command.ownerId && r.datasetId == command.datasetId &&
            r.restoreId == command.restoreId && r.kind == command.kind && r.key == command.key && r.action == command.action)
        if (r.accepted) {
            require(r.reason == null && r.generation != null && uuid.matches(r.generation) && r.revision != null && r.revision >= 0)
            when (command.action) {
                "CREATE" -> require(r.generation != command.generation)
                "UPDATE" -> require(r.generation == command.generation && r.revision >= requireNotNull(command.revision))
                "DELETE" -> require(r.generation == command.generation && r.revision == command.revision)
            }
        } else require(r.status in setOf("REJECTED", "CONFLICT") && !r.reason.isNullOrBlank() &&
            r.generation == null && r.revision == null)
        return r
    }
}
