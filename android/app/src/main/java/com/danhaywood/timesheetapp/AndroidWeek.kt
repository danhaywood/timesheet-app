package com.danhaywood.timesheetapp

import java.time.LocalDate
import java.util.UUID
import timesheet.shared.WeekRequest
import timesheet.shared.aliasValues

internal data class AndroidDay(val date: String, val entries: List<AllocationRow>, val links: List<LinkRow>,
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
    val week = WeekRequest(dan.toString(), monday.toString()).decode(bytes)
    val owner = with(week.owner) {
        require(incrementSeconds == 900L) { "Unsupported timeline increment" }
        WeekOwner(id, revision, name, active, incrementSeconds, wholeMinutes)
    }
    val keys = mutableMapOf<String, String>()
    val refs = mutableListOf<ServerReference>()
    fun local(kind: String, id: String, revision: Long): String {
        val key = UUID.randomUUID().toString()
        keys[id] = key
        refs += ServerReference(owner.id, "$kind/$key", id, revision)
        return key
    }
    val clients = week.clients!!.requireNoNulls().map {
        ClientRow(local("client", it.id, it.revision), it.name, it.name.nameKey(),
            it.included, it.ticketPrefix, it.ticketPolicy)
    }
    val aliases = mutableListOf<AliasRow>()
    val projects = week.projects!!.requireNoNulls().map {
        val key = local("project", it.id, it.revision)
        it.aliasValues.forEachIndexed { index, alias -> aliases += AliasRow(key, alias.nameKey(), alias, index) }
        ProjectRow(key, it.name, 0xff000000.toInt() or it.colour.drop(1).toInt(16), it.palettePosition,
            it.active, it.name.nameKey(), keys.getValue(it.clientId), it.description)
    }
    val tickets = week.tickets!!.requireNoNulls().map {
        TicketRow(local("ticket", it.id, it.revision), keys.getValue(it.clientId), it.number,
            it.number.lowercase(), it.summary.orEmpty(), it.description.orEmpty(),
            it.summary == null, it.description == null)
    }
    val days = week.days!!.requireNoNulls().map { day ->
        day.id?.let { refs += ServerReference(owner.id, "day/${day.date}", it, day.revision) }
        val links = mutableListOf<LinkRow>()
        val ready = mutableMapOf<String, Boolean>()
        val entries = day.activities!!.requireNoNulls().map { activity ->
            val key = local("entry", activity.id, activity.revision)
            ready[key] = activity.ready
            for (link in activity.links!!.requireNoNulls()) {
                links += LinkRow(local("link", link.id, link.revision), key,
                    keys.getValue(link.ticketId), link.allocatedSeconds)
            }
            val start = activity.startSecond
            AllocationRow(key, keys.getValue(activity.projectId), day.date,
                if (start == null) 0 else (start / 60).toInt(),
                if (start == null) 0 else ((start + activity.durationSeconds) / 60).toInt(),
                activity.notes.orEmpty(), activity.durationSeconds.takeIf { start == null }, activity.notes == null)
        }
        AndroidDay(day.date, entries, links, ready)
    }
    return AndroidWeek(owner, clients, projects, aliases, tickets, days, refs)
}
