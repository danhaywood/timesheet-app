package com.danhaywood.timesheetapp

import java.time.LocalDate
import java.util.UUID
import timesheet.shared.WeekRequest
import timesheet.shared.aliasValues
import timesheet.shared.numbers

internal data class AndroidDay(val date: String, val entries: List<AllocationRow>,
    val ready: Map<String, Boolean>)

internal data class AndroidWeek(
    val owner: WeekOwner,
    val clients: List<ClientRow>,
    val projects: List<ProjectRow>,
    val aliases: List<AliasRow>,
    val tickets: List<TicketRow>,
    val days: List<AndroidDay>,
    val references: List<ServerReference>
)

// The caller supplies Dan's trusted identity independently of the response.
// Local keys belong only to this preview until a later reconciliation step.
internal fun previewWeek(dan: UUID, monday: LocalDate, bytes: ByteArray): AndroidWeek {
    return mapAndroidWeek(WeekRequest(dan.toString(), monday.toString()).decode(bytes))
}

internal fun mapAndroidWeek(week: timesheet.shared.graphql.TypedWeekQuery.TypedWeek): AndroidWeek {
    val owner = with(week.owner) {
        require(recordsTimes && incrementSeconds == 900L) { "Unsupported timeline increment" }
        WeekOwner(id, revision, name, active, incrementSeconds, wholeMinutes, recordsTimes)
    }
    val keys = mutableMapOf<String, String>()
    val refs = mutableListOf<ServerReference>()
    fun local(kind: String, id: String, revision: Long): String {
        val key = if (kind == "entry") id else UUID.randomUUID().toString()
        keys["$kind/$id"] = key
        refs += ServerReference(owner.id, "$kind/$id", id, revision)
        return key
    }
    val clients = week.clients!!.requireNoNulls().map {
        ClientRow(local("client", it.clientCode, it.revision), it.name, it.name.nameKey(),
            it.included, it.ticketPrefix, it.ticketPolicy, it.clientCode)
    }
    val aliases = mutableListOf<AliasRow>()
    val projects = week.projects!!.requireNoNulls().map {
        val key = local("project", it.projectCode, it.revision)
        it.aliasValues.forEachIndexed { index, alias -> aliases += AliasRow(key, alias.nameKey(), alias, index) }
        ProjectRow(key, it.name, 0xff000000.toInt() or it.colour.drop(1).toInt(16), it.palettePosition,
            it.active, it.name.nameKey(), keys.getValue("client/${it.clientCode}"), it.description, it.projectCode)
    }
    val tickets = week.tickets!!.requireNoNulls().map {
        TicketRow(local("ticket", it.ticketNumber, it.revision), keys.getValue("client/${it.clientCode}"), it.ticketNumber,
            it.ticketNumber.lowercase(), it.summary.orEmpty(), it.description.orEmpty(),
            it.summary == null, it.description == null)
    }
    val days = week.days!!.requireNoNulls().map { day ->
        if (day.persisted) refs += ServerReference(owner.id, "day/${day.date}", day.date, day.revision)
        val ready = mutableMapOf<String, Boolean>()
        val entries = day.activities!!.requireNoNulls().map { activity ->
            val key = local("entry", activity.id, activity.revision)
            ready[key] = activity.ready
            val start = requireNotNull(activity.startSecond)
            AllocationRow(key, keys.getValue("project/${activity.projectCode}"), day.date,
                start / 60, ((start + activity.durationSeconds) / 60).toInt(),
                activity.notes.orEmpty(), nullNotes = activity.notes == null,
                ticketNumbers = activity.numbers.storedNumbers(), origin = ActivityOrigin.valueOf(activity.origin))
        }
        AndroidDay(day.date, entries, ready)
    }
    return AndroidWeek(owner, clients, projects, aliases, tickets, days, refs)
}
