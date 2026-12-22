package timesheet.shared

import kotlinx.serialization.*
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.*
import kotlinx.serialization.json.*

// DayEdits compares these WeekView snapshots with the current server records.
// Preserve versions, order and export status independently of the generated read projection.
@Serializable
data class DayBase(val date: String, val id: String?, val revision: Long, val entries: List<EntryBase>)

@Serializable
data class EntryBase(
    val id: String, val version: Long, val project: String, val start: Int?, val seconds: Long,
    val notes: String?, val status: String, val links: List<LinkBase>
)

@Serializable
data class LinkBase(val id: String, val version: Long, val ticket: String, val seconds: Long?)

@Serializable
data class ProjectBase(
    val id: String, val version: Long, val name: String, val client: String, val clientName: String,
    val clientVersion: Long, val colour: String, val active: Boolean, val ticketPrefix: String? = null
)

@Serializable
data class TicketInput(
    val number: String, val id: String? = null, val version: Long? = null,
    val client: String? = null, val summary: String? = null
) {
    init {
        require((id == null) == (version == null))
    }
}

// The default is omitted by kotlinx.serialization. A supplied value may itself be null.
@Serializable(with = FieldSerializer::class)
sealed interface Field<out T> {
    data object Unchanged : Field<Nothing>
    data class Set<T>(val value: T) : Field<T>
}

class FieldSerializer<T>(private val delegate: KSerializer<T>) : KSerializer<Field<T>> {
    override val descriptor: SerialDescriptor = delegate.descriptor
    override fun serialize(encoder: Encoder, value: Field<T>) {
        require(value is Field.Set)
        encoder.encodeSerializableValue(delegate, value.value)
    }
    override fun deserialize(decoder: Decoder) = Field.Set(decoder.decodeSerializableValue(delegate))
}

@Serializable
data class DayPatch(
    val start: Field<Int?> = Field.Unchanged,
    val seconds: Field<Long> = Field.Unchanged,
    val notes: Field<String?> = Field.Unchanged,
    val tickets: Field<List<TicketInput>> = Field.Unchanged
)

@Serializable
enum class EditKind {
    @SerialName("create") CREATE,
    @SerialName("correct") CORRECT,
    @SerialName("boundary") BOUNDARY,
    @SerialName("delete") DELETE
}

@Serializable
data class LinkTransfer(val link: String, val destination: String)

@Serializable
data class DayCommand(
    val operation: String, val owner: String, val kind: EditKind,
    val base: DayBase, val project: ProjectBase, val activity: String? = null,
    val right: String? = null, val boundary: Int? = null, val patch: DayPatch? = null,
    val target: ProjectBase? = null, val transfer: LinkTransfer? = null,
    val ticketVersions: Map<String, Long>? = null
) {
    init {
        require(uuid.matches(operation) && uuid.matches(owner) && base.revision >= 0)
        require(transfer == null || (kind == EditKind.CORRECT && target != null && patch == DayPatch()))
        require(target == null || kind == EditKind.CORRECT || kind == EditKind.BOUNDARY)
        require((kind == EditKind.CREATE) == (activity == null))
        require((kind == EditKind.CREATE || kind == EditKind.CORRECT) == (patch != null))
        require((kind == EditKind.BOUNDARY) == (right != null))
        require((kind == EditKind.BOUNDARY) == (boundary != null))
    }
}

sealed interface SaveResult {
    data class Accepted(val operation: String, val revision: Long) : SaveResult
    data class Conflict(val attempted: DayCommand, val current: DayBase, val message: String) : SaveResult
    data class Invalid(val operation: String, val message: String) : SaveResult
}

@Serializable
private data class Receipt(
    val status: String, val operation: String, val revision: Long,
    val message: String? = null, val attempted: DayCommand? = null, val current: DayBase? = null
)

private const val save = "mutation Save(\$input:String!){timesheet_WeeklyEditor__submit(command:\$input)}"

/** Retain the encoded command unchanged for delivery attempts, including after a restart. */
class DaySave private constructor(val input: String) {
    constructor(command: DayCommand) : this(Json.encodeToString(command))

    private val original = Json.decodeFromString<DayCommand>(input)
    val body: String = buildJsonObject {
        require(input.length <= 250000)
        put("query", save)
        putJsonObject("variables") { put("input", input) }
    }.toString()

    companion object {
        fun restore(input: String) = DaySave(input)
    }

    /** Malformed or partial responses throw and leave delivery unconfirmed. */
    fun decode(response: String): SaveResult {
        val root = Json.parseToJsonElement(response).jsonObject
        require("errors" !in root)
        val payload = root.getValue("data").jsonObject.getValue("timesheet_WeeklyEditor__submit").jsonPrimitive
        require(payload.isString)
        val result = Json.decodeFromString<Receipt>(payload.content)
        require(result.operation == original.operation)
        return when (result.status) {
            "accepted" -> {
                require(result.revision >= 0 && result.current == null && result.attempted == null)
                SaveResult.Accepted(result.operation, result.revision)
            }
            "conflict" -> {
                val day = requireNotNull(result.current)
                require(result.attempted == original && day.date == original.base.date)
                require(day.revision >= 0 && day.revision == result.revision)
                SaveResult.Conflict(original, day, requireNotNull(result.message))
            }
            "invalid" -> SaveResult.Invalid(result.operation, requireNotNull(result.message))
            else -> error("Unknown Save status")
        }
    }
}
