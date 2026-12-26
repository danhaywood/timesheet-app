package com.danhaywood.timesheetapp

import androidx.room.withTransaction
import kotlinx.serialization.json.Json
import org.json.JSONObject
import timesheet.shared.*

internal const val restoreCheck = "Check activity after restore"

internal fun AllocationRow.values(code: String) = BookingValues(id, origin.name, code,
    BookingInterval(start * 60, (end - start) * 60L), description.takeUnless { nullNotes && it.isEmpty() }, ticketNumbers.readNumbers())

private fun BookingValues?.describe(): String {
    if (this == null) return "Deleted"
    val start = requireNotNull(interval.start) / 60
    val end = start + (interval.seconds / 60).toInt()
    val membership = ticketNumbers.joinToString().ifEmpty { "No tickets" }
    return "$project · ${time(start)}–${time(end)} · $origin · $membership · " + (notes ?: "No notes")
}

internal fun BookingValues.row(date: String, projectId: String): AllocationRow {
    val start = requireNotNull(interval.start) / 60
    return AllocationRow(id, projectId, date, start, start + (interval.seconds / 60).toInt(),
        notes.orEmpty(), nullNotes = notes == null, ticketNumbers = ticketNumbers.storedNumbers(),
        origin = ActivityOrigin.valueOf(origin))
}

internal class BookingCatalogue(val download: CatalogueDownload, evidence: List<Evidence>,
    projects: List<ProjectRow>, tickets: List<TicketRow>) {
    val byCode = projects.associateBy { it.code }
    val codes = projects.associate { it.id to it.code }
    private val ticketOwners = tickets.associate { it.number to it.clientId }
    private val known = evidence.associate { it.record to it.generation }
    private fun verified(key: String, generation: String? = download.generations[key]) =
        generation != null && generation == known[key] && generation == download.generations[key]

    fun matches(e: SyncedBooking) = verified("project/" + e.project, e.projectGeneration) &&
        e.ticketNumbers.indices.all { verified("ticket/" + e.ticketNumbers[it], e.ticketGenerations[it]) }

    fun compatible(v: BookingValues): Boolean {
        val client = byCode[v.project]?.clientId ?: return false
        return verified("project/" + v.project) && v.ticketNumbers.all {
            verified("ticket/$it") && ticketOwners[it] == client
        }
    }
}

internal suspend fun TimesheetDatabase.bookingCatalogue(download: CatalogueDownload) =
    BookingCatalogue(download, association().evidence(), projects().projects(), tickets().all())

internal data class BookingWork(val date: String, val local: BookingValues?, val remote: SyncedBooking?,
    val saves: List<PendingRow>)

internal fun PendingRow.bookingIds() = edit().targets.filter { it.startsWith("entry/") }.map { it.substringAfter('/') }

internal fun PendingRow.pairUnit(): BookingUnit? {
    val change = edit()
    val keys = change.targets.filter { it.startsWith("entry/") }
    if (keys.size != 2 || keys.any { it !in change.before || it !in change.after }) return null
    fun bothChanged(field: String) = keys.all {
        JSONObject(change.before.getValue(it)).getString(field) != JSONObject(change.after.getValue(it)).getString(field)
    }
    return if (bothChanged("ticketNumbers")) BookingUnit.MEMBERSHIP else BookingUnit.INTERVAL
}

internal suspend fun TimesheetDatabase.receiveActivities(
    download: CatalogueDownload, expected: String?, page: ActivityPage, guard: suspend () -> Unit = {}
): SyncReport = withTransaction {
    guard()
    val id = download.identity
    check(association().read()?.identity() == id)
    require(page.ownerId == id.ownerId && page.restoreId == id.restoreId && page.datasetId == id.datasetId)
    val scope = id.scopeKey()
    val dao = activities()
    val current = dao.feed(scope)?.cursor
    if (page.cursor == current) return@withTransaction SyncReport()
    check(current == expected && (page.previous == null || page.previous == current))
    val prior = dao.days(scope).associate { it.date to it.day() }
    if (page.previous == null) dao.reset(scope)
    for (day in page.days) {
        val old = prior[day.date]
        require(old == null || day.revision > old.revision || day == old)
        for (entry in day.entries) {
            require(entry.start?.rem(900) == 0 && entry.seconds % 900 == 0L)
            require(old == null || entry.id !in old.deleted)
            old?.entries?.find { it.id == entry.id }?.let {
                require(entry.origin == it.origin && entry.version >= it.version)
            }
        }
        dao.save(DownloadedDay(scope,day.date,Json.encodeToString(ActivityDay.serializer(),day)))
    }
    val report = SyncReport()
    reconcileBookings(download,report)
    guard()
    dao.save(FeedState(scope,page.cursor))
    report
}

internal suspend fun TimesheetDatabase.reconcileBookings(download: CatalogueDownload, report: SyncReport): Map<String, BookingWork> {
    val scope = download.identity.scopeKey()
    val dao = activities()
    val catalogue = bookingCatalogue(download)
    val days = dao.days(scope).map { it.day() }
    val seen = mutableMapOf<String,ActivityDay>()
    val remote = days.flatMap { day ->
        for (id in day.deleted + day.entries.map { it.id }) require(seen.put(id,day) == null)
        day.entries
    }.associateBy { it.id }
    val bases = dao.bases(scope).associateBy { it.uuid }
    val rows = dao.local().associateBy { it.id }
    val queue = pending().all()
    val done = sync().resolved().map { it.logical to it.record }.toSet()
    val pending = queue.flatMap { row ->
        row.bookingIds().filter { row.operation to "entry/$it" !in done }.map { it to row }
    }.groupBy({ it.first }, { it.second })
    val uncertain = dao.uncertain().flatMap { it.command().affected() }.toSet()
    val work = mutableMapOf<String,BookingWork>()
    val decisions = mutableMapOf<String,BookingDecision>()
    for (id in seen.keys + bases.keys + rows.keys + pending.keys) {
        val key = "entry/$id"
        val base = bases[id]
        val old = base?.booking()
        val day = seen[id]
        val server = remote[id]
        val local = rows[id]?.let { it.values(catalogue.codes.getValue(it.projectId)) }
        val saves = pending[id].orEmpty()
        val first = saves.firstOrNull()?.edit()
        val saved = first?.let { it.before[key] ?: it.after[key] }?.let { JSONObject(it).getString("date") }
        val dates = listOfNotNull(base?.date, rows[id]?.date, day?.date, saved).distinct()
        require(dates.size == 1)
        work[id] = BookingWork(dates.single(),local,server,saves)
        val reason = when {
            base?.issue == restoreCheck && (server == null || old?.copy(version = server.version) != server) -> restoreCheck
            id in uncertain -> "Awaiting verified reply"
            saves.any { it.delivery == Delivery.Sent || it.delivery == Delivery.Conflict } -> "Legacy delivery requires review"
            base != null && day != null && day.revision < base.revision -> "Awaiting accepted day"
            server != null && !catalogue.matches(server) -> "Check project and ticket generations"
            old != null && local == null && saves.isEmpty() -> "Unverified local deletion"
            old != null && server == null && day == null -> "Missing without deletion evidence"
            old == null && local == null && saves.isNotEmpty() && first?.before?.containsKey(key) == true -> "Missing comparison base"
            else -> null
        }
        if (reason != null) report.held[key] = reason
        decisions[id] = if (reason != null) BookingDecision(local,review = true)
        else ActivityComparison.compare(old?.values(), local, server?.values(), day != null && server == null,
            first != null && key !in first.before && local?.origin == "ANDROID", catalogue::compatible)
    }
    val outgoing = mutableMapOf<String,BookingWork>()
    val staged = mutableSetOf<String>()
    val pairs = mutableListOf<Pair<List<String>,BookingUnit>>()
    for (row in queue) {
        val unit = row.pairUnit() ?: continue
        val ids = row.bookingIds()
        if (ids.any { row !in pending[it].orEmpty() }) continue
        pairs += ids to unit
        // A pair may depend on an offline creation. Establish the original
        // booking first, keeping the paired save intact for the next comparison.
        val newIds = ids.filter { bases[it]?.booking() == null && remote[it] == null }
        if (newIds.isNotEmpty() || ids.any { it in staged }) {
            staged += ids
            for (id in newIds) {
                val item = work.getValue(id)
                val prior = item.saves.takeWhile { it != row }
                if (prior.isEmpty() || decisions.getValue(id).review || item.local == null) continue
                val original = JSONObject(row.edit().before.getValue("entry/$id"))
                val start = original.getInt("start")
                val numbers = original.getJSONArray("ticketNumbers")
                val creation = item.local.copy(project = original.getString("projectCode"),
                    interval = BookingInterval(start * 60,(original.getInt("end") - start) * 60L),
                    notes = if (original.isNull("description")) null else original.getString("description"),
                    ticketNumbers = List(numbers.length()) { numbers.getString(it) })
                if (catalogue.compatible(creation))
                    outgoing.putIfAbsent(id,item.copy(local = creation,saves = prior))
            }
        }
    }
    // A booking can share both boundaries. Propagate a hold or override back
    // along the chain before committing any half of the connected adjustments.
    do {
        var changed = false
        for ((ids,unit) in pairs) {
            if (ids.any { it in staged }) {
                if (staged.addAll(ids)) changed = true
                continue
            }
            val before = ids.map(decisions::getValue)
            val paired = ActivityComparison.paired(unit,before,ids.map { remote[it]?.values() },catalogue::compatible)
            if (paired != before) {
                decisions.putAll(ids.zip(paired))
                changed = true
            }
        }
    } while (changed)
    for ((id,decision) in decisions) {
        val key = "entry/$id"
        if (id in staged) {
            if (id !in outgoing) report.held.putIfAbsent(key,"Waiting for paired booking")
            continue
        }
        val item = work.getValue(id)
        val (date,local,server,saves) = item
        val base = bases[id]
        val value = decision.value
        val web = server?.values()
        if (decision.review || value != web && saves.isEmpty()) {
            val reason = report.held.getOrPut(key) { "Review identity, baseline or catalogue references" }
            dao.save((base ?: BookingBase(scope,id,date,0,null,null)).copy(issue = if (base?.issue == restoreCheck) restoreCheck else reason))
            continue
        }
        if (value != local) {
            if (value == null) timesheet().delete(date,id)
            else {
                val row = value.row(date,catalogue.byCode.getValue(value.project).id)
                if (local == null) timesheet().insert(row) else timesheet().update(row)
            }
            when {
                decision.overridden.isNotEmpty() -> {
                    report.corrections += key
                    val operations = saves.joinToString { it.operation }
                    sync().insert(Correction(record = "$date · $key", field = "Web override " +
                        decision.overridden.joinToString() + " · " + operations,
                        local = local.describe(), web = web.describe()))
                }
                value == web -> report.downloads += key
                else -> report.merges += key
            }
        }
        val next = BookingBase(scope,id,date,seen[id]?.revision ?: base?.revision ?: 0,
            server?.let { Json.encodeToString(SyncedBooking.serializer(),it) },null)
        if (next != base) dao.save(next)
        if (value == web) {
            sync().resolve(key,saves.map { it.operation }.toSet(),
                if (decision.overridden.isEmpty()) "converged" else "web",queue)
        } else outgoing[id] = item.copy(local = value)
    }
    return outgoing
}

internal fun ActivityCommand.affected() = listOfNotNull(activityId,edit.right ?: edit.transfer?.destination)
