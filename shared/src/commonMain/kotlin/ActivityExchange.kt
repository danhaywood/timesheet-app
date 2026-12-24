package timesheet.shared

import kotlinx.datetime.LocalDate
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.*
import timesheet.shared.graphql.ApplyActivityChangeMutation
import timesheet.shared.graphql.MyActivityChangesQuery
import timesheet.shared.graphql.MyActivitySnapshotQuery

@Serializable
data class ActivityPage(
    val datasetId: String, val restoreId: String, val ownerId: String, val writable: Boolean,
    val previous: String?, val cursor: String, val more: Boolean, val days: List<ActivityDay>
)

@Serializable
data class ActivityDay(val date: String, val revision: Long, val entries: List<SyncedBooking>, val deleted: List<String>)

@Serializable
data class SyncedBooking(
    val id: String, val version: Long, val origin: String, val project: String, val projectGeneration: String,
    val start: Int?, val seconds: Long, val notes: String?, val ticketNumbers: List<String>,
    val ticketGenerations: List<String>
) {
    fun values() = BookingValues(id, origin, project, BookingInterval(start, seconds), notes, ticketNumbers)
}

private fun validNumbers(numbers: List<String>) = numbers.distinct().size == numbers.size &&
    numbers.all { it.isNotBlank() && it.length <= 255 && it == it.trim().uppercase() && ',' !in it }

private fun validTime(start: Int?, seconds: Long) = seconds > 0 &&
    (start == null || start in 0..86399 && seconds <= 86400L - start)

class ActivityRead(private val identity: CatalogueIdentity, private val cursor: String? = null) {
    init { require(cursor == null || uuid.matches(cursor)) }

    fun body() = if (cursor == null) MyActivitySnapshotQuery().requestBody()
        else MyActivityChangesQuery(cursor).requestBody()

    fun decode(bytes: ByteArray): ActivityPage {
        val value = if (cursor == null)
            MyActivitySnapshotQuery().checked(bytes).simple?.timesheet_WeeklyEditor?.myActivitySnapshot
        else MyActivityChangesQuery(cursor).checked(bytes).simple?.timesheet_WeeklyEditor?.myActivityChanges
        val page = Json.decodeFromString<ActivityPage>(requireNotNull(value))
        require(Json.parseToJsonElement(value) == Json.encodeToJsonElement(page))
        require(page.ownerId == identity.ownerId && page.datasetId == identity.datasetId && page.restoreId == identity.restoreId)
        require(page.previous == cursor && uuid.matches(page.cursor) && page.cursor != cursor)
        require(if (cursor == null) !page.more else page.days.size <= 50 && (!page.more || page.days.isNotEmpty()))
        val dates = mutableSetOf<LocalDate>()
        val ids = mutableSetOf<String>()
        for (day in page.days) {
            require(dates.add(LocalDate.parse(day.date)) && day.revision >= 0)
            require(day.deleted.all { uuid.matches(it) && ids.add(it) })
            for (e in day.entries) {
                require(uuid.matches(e.id) && ids.add(e.id) && e.version >= 0)
                require(e.origin in setOf("ANDROID","WEB","IMPORT") && validTime(e.start,e.seconds))
                require(e.project.isNotBlank() && uuid.matches(e.projectGeneration) && validNumbers(e.ticketNumbers))
                require(e.ticketGenerations.size == e.ticketNumbers.size && e.ticketGenerations.all(uuid::matches))
            }
        }
        return page
    }
}

@Serializable
data class ActivityCommand(
    val datasetId: String, val restoreId: String, val ownerId: String, val activityId: String,
    val generations: Map<String,String>, val edit: DayCommand
) {
    init {
        require(listOf(datasetId,restoreId,ownerId,activityId).all(uuid::matches))
        require(edit.owner == ownerId && (edit.kind == EditKind.CREATE || edit.activity == activityId))
        require(generations.values.all(uuid::matches) && generations.containsKey("P/" + edit.project.id))
        edit.target?.let { require(generations.containsKey("P/" + it.id)) }
        val versions = requireNotNull(edit.ticketVersions)
        require(versions.all { (n,v) -> v >= 0 && generations.containsKey("T/$n") })
        fun verifyBase(id: String, project: String) {
            require(edit.base.persisted && uuid.matches(id))
            val row = edit.base.entries.single { it.id == id }
            require(row.project == project && row.version >= 0 && generations.containsKey("P/" + row.project))
            require(validNumbers(row.ticketNumbers) && row.ticketNumbers.all(versions::containsKey))
        }
        edit.activity?.let { verifyBase(it,edit.project.id) }
        (edit.right ?: edit.transfer?.destination)?.let {
            require(it != activityId)
            verifyBase(it,edit.target?.id ?: edit.project.id)
        }
        val membership = edit.patch?.ticketNumbers
        if (membership is Field.Set) require(validNumbers(membership.value) && membership.value.all(versions::containsKey))
    }
}

@Serializable
data class ActivityReceipt(
    val datasetId: String, val restoreId: String, val ownerId: String, val activityId: String,
    val operation: String, val kind: EditKind, val status: String, val revision: Long, val current: DayBase
) {
    val accepted get() = status == "accepted"
}

class ActivityWrite private constructor(val input: String) {
    constructor(command: ActivityCommand) : this(Json.encodeToString(command))
    companion object { fun restore(input: String) = ActivityWrite(input) }

    private val request = Json.decodeFromString<ActivityCommand>(input)
    private val mutation = ApplyActivityChangeMutation(input)
    fun body() = mutation.requestBody()

    fun decode(bytes: ByteArray): ActivityReceipt {
        val value = requireNotNull(mutation.checked(bytes).timesheet_WeeklyEditor__applyActivityChange)
        val result = Json.decodeFromString<ActivityReceipt>(value)
        val edit = request.edit
        require(Json.parseToJsonElement(value) == Json.encodeToJsonElement(result))
        require(result.ownerId == request.ownerId && result.datasetId == request.datasetId &&
            result.restoreId == request.restoreId && result.activityId == request.activityId)
        require(result.operation == edit.operation && result.kind == edit.kind &&
            result.status in setOf("accepted","conflict","invalid"))
        val day = result.current
        require(day.date == edit.base.date && result.revision >= 0 && result.revision == day.revision)
        require(day.entries.distinctBy { it.id }.size == day.entries.size)
        require(day.entries.all { uuid.matches(it.id) && it.version >= 0 && it.project.isNotBlank() &&
            validNumbers(it.ticketNumbers) && validTime(it.start,it.seconds) })
        if (result.accepted) {
            require(day.persisted && day.revision > edit.base.revision)
            require(day.entries.any { it.id == request.activityId } == (edit.kind != EditKind.DELETE))
            val other = edit.right ?: edit.transfer?.destination
            require(other == null || day.entries.any { it.id == other })
        }
        return result
    }
}
