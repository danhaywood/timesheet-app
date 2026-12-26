package com.danhaywood.timesheetapp

import androidx.room.withTransaction
import java.util.UUID
import kotlinx.serialization.json.Json
import org.json.JSONObject
import timesheet.shared.*
import timesheet.shared.EditKind as Kind

private fun BookingValues.patch(old: BookingValues?): DayPatch {
    fun <T> field(value: T, previous: T?): Field<T> =
        if (old == null || value != previous) Field.Set(value) else Field.Unchanged
    return DayPatch(field(interval.start,old?.interval?.start),field(interval.seconds,old?.interval?.seconds),
        field(notes,old?.notes),field(ticketNumbers,old?.ticketNumbers))
}

private fun SyncedBooking.entry() = EntryBase(id,version,project,start,seconds,notes,"",ticketNumbers)

private fun CatalogueDownload.palette(code: String): ProjectBase {
    val p = projects.single { it.code == code }
    val c = clients.single { it.id == p.clientId }
    fun version(key: String) = snapshot.references.single { it.record == key }.revision
    return ProjectBase(code,version("project/$code"),p.name,c.code,c.name,version("client/" + c.code),
        colours[code] ?: "#%06X".format(p.argb and 0xffffff),p.active,c.ticketPrefix)
}

private data class PairEdit(val left: String, val right: String, val boundary: Int?, val ticket: String?,
    val save: PendingRow) {
    fun projected(booking: BookingWork): BookingValues {
        val old = booking.remote!!.values()
        if (boundary == null) return old.copy(ticketNumbers = booking.local!!.ticketNumbers)
        val start = old.interval.start!!
        val interval = if (old.id == left) BookingInterval(start,(boundary - start).toLong())
            else BookingInterval(boundary,start + old.interval.seconds - boundary)
        return old.copy(interval = interval)
    }
}

// Only pair changes that still differ from the downloaded records on both sides.
private fun paired(row: PendingRow, ids: List<String>, unit: BookingUnit, work: Map<String,BookingWork>): PairEdit? {
    val rows = ids.map { work.getValue(it) }
    if (rows.any { it.remote == null || it.local == null }) return null
    if (unit == BookingUnit.INTERVAL) {
        if (rows.any { it.remote!!.values().interval == it.local!!.interval }) return null
        val (a,b) = rows.sortedBy { it.remote!!.start }
        val l = a.remote!!
        val r = b.remote!!
        require(l.start!! + l.seconds == r.start!!.toLong())
        val boundary = JSONObject(row.edit().after.getValue("entry/" + r.id)).getInt("start") * 60
        if (boundary == r.start) return null
        require(boundary > l.start!! && boundary < r.start!! + r.seconds)
        return PairEdit(l.id,r.id,boundary,null,row)
    }
    if (rows.any { it.remote!!.ticketNumbers == it.local!!.ticketNumbers }) return null
    val (a,b) = rows.sortedBy { it.local!!.ticketNumbers.size - it.remote!!.ticketNumbers.size }
    val number = (a.remote!!.ticketNumbers - a.local!!.ticketNumbers.toSet()).single()
    require(a.remote!!.ticketNumbers - number == a.local!!.ticketNumbers &&
        b.remote!!.ticketNumbers + number == b.local!!.ticketNumbers)
    return PairEdit(a.remote!!.id,b.remote!!.id,null,number,row)
}

private fun CatalogueDownload.command(day: ActivityDay?, id: String, pair: PairEdit?,
    work: Map<String,BookingWork>): ActivityCommand {
    val first = pair?.left ?: id
    val item = work.getValue(first)
    val remote = item.remote
    val next = item.local
    val other = pair?.let { work.getValue(it.right).remote!! }
    val kind = when {
        pair?.boundary != null -> Kind.BOUNDARY
        remote == null -> Kind.CREATE
        next == null -> Kind.DELETE
        else -> Kind.CORRECT
    }
    val project = remote?.project ?: next!!.project
    val target = other?.project ?: next?.project?.takeUnless { it == project }
    val patch = when {
        pair?.ticket != null -> DayPatch()
        kind == Kind.CREATE || kind == Kind.CORRECT -> next!!.patch(remote?.values())
        else -> null
    }
    val tickets = (remote?.ticketNumbers.orEmpty() + other?.ticketNumbers.orEmpty() +
        next?.ticketNumbers.orEmpty()).distinct()
    val guards = buildMap {
        for (code in listOfNotNull(project,target)) put("P/$code", generations.getValue("project/$code"))
        for (number in tickets) put("T/$number", generations.getValue("ticket/$number"))
    }
    val edit = DayCommand(UUID.randomUUID().toString(),owner.id,kind,
        DayBase(item.date,day != null,day?.revision ?: 0,day?.entries.orEmpty().map { it.entry() }),
        palette(project),remote?.id,if (pair?.boundary != null) pair.right else null,pair?.boundary,patch,
        target?.let { palette(it) },pair?.ticket?.let { LinkTransfer(it,pair.right) },
        tickets.associateWith { number -> snapshot.references.single { it.record == "ticket/$number" }.revision })
    return ActivityCommand(identity.datasetId,identity.restoreId,owner.id,first,guards,edit)
}

internal suspend fun TimesheetDatabase.freezeBooking(download: CatalogueDownload, writable: Boolean,
    skip: Map<String,String>, report: SyncReport, guard: suspend () -> Unit = {}): BookingAttempt? = withTransaction {
    guard()
    check(association().read()?.identity() == download.identity)
    val scope = download.identity.scopeKey()
    check(activities().feed(scope) != null)
    val work = reconcileBookings(download,report)
    val days = activities().days(scope).associate { it.date to it.day() }
    val pairs = mutableMapOf<String,PairEdit>()
    for (row in pending().all()) {
        val unit = row.pairUnit() ?: continue
        val ids = row.bookingIds()
        if (ids.any { row !in work[it]?.saves.orEmpty() }) continue
        try {
            if (ids.any { it in pairs }) {
                ids.filterNot { it in pairs }.forEach { report.held["entry/$it"] = "Waiting for earlier pair" }
                continue
            }
            val pair = paired(row,ids,unit,work) ?: continue
            for (id in ids) pairs[id] = pair
        } catch (_: IllegalArgumentException) {
            for (id in ids) report.held["entry/$id"] = "Review paired change"
        }
    }
    for ((id,item) in work) {
        val key = "entry/$id"
        val pair = pairs[id]
        val reason = when {
            key in skip -> skip[key]
            !writable -> "Activity write permission required"
            key in report.held -> report.held[key]
            pair != null && listOf(pair.left,pair.right).any { "entry/$it" in skip } -> "Paired change blocked"
            else -> null
        }
        if (reason != null) {
            report.held[key] = reason
            continue
        }
        val command = download.command(days[item.date],id,pair,work)
        val previous = status().latestBooking(scope,command.activityId)
        if (previous?.outcome != null && JSONObject(previous.outcome).getString("status") == "invalid") {
            val prior = previous.command()
            if (prior.copy(edit = prior.edit.copy(operation = command.edit.operation)) == command) {
                for (uuid in command.affected()) report.held["entry/$uuid"] = "Activity invalid. Review booking."
                continue
            }
        }
        val parts = JSONObject()
        for (affected in command.affected()) {
            val part = work.getValue(affected)
            val covered = part.saves.takeWhile { pair == null || it.sequence <= pair.save.sequence }
            val saves = covered.map { it.operation }
            saves.forEach { check(sync().lock(it) == 1) }
            // A boundary or transfer can leave an independent edit to send afterwards.
            val projected = pair?.projected(part) ?: part.local
            val complete = projected == part.local || pair != null && covered.size < part.saves.size &&
                covered.size == 1 && pair.boundary != null &&
                projected!!.copy(interval = part.local!!.interval) == part.local
            parts.put(affected,JSONObject().put("saves",saves.joinToString(","))
                .put("complete",complete).put("origin",projected?.origin ?: part.remote!!.origin))
        }
        guard()
        return@withTransaction BookingAttempt(command.edit.operation,scope,ActivityWrite(command).input,parts.toString())
            .also { activities().insert(it) }
    }
    null
}

internal suspend fun TimesheetDatabase.finishBooking(attempt: BookingAttempt, receipt: ActivityReceipt,
    guard: suspend () -> Unit = {}) = withTransaction {
    guard()
    val identity = requireNotNull(association().read()).identity()
    require(identity.scopeKey() == attempt.scope && receipt.ownerId == identity.ownerId &&
        receipt.datasetId == identity.datasetId && receipt.restoreId == identity.restoreId)
    val command = attempt.command()
    require(receipt.operation == attempt.operation && receipt.kind == command.edit.kind &&
        receipt.activityId == command.activityId && receipt.current.date == command.edit.base.date)
    if (attempt !in activities().uncertain()) return@withTransaction
    activities().update(attempt.copy(outcome = Json.encodeToString(ActivityReceipt.serializer(),receipt)))
    if (!receipt.accepted) return@withTransaction
    val queue = pending().all()
    val bases = activities().bases(attempt.scope).associateBy { it.uuid }
    for (id in command.affected()) {
        val part = JSONObject(attempt.parts).getJSONObject(id)
        val entry = receipt.current.entries.singleOrNull { it.id == id }
        require((entry == null) == (receipt.kind == Kind.DELETE))
        val agreed = entry?.let {
            SyncedBooking(id,it.version,part.getString("origin"),it.project,
                command.generations.getValue("P/" + it.project),it.start,it.seconds,it.notes,it.ticketNumbers,
                it.ticketNumbers.map { n -> command.generations.getValue("T/$n") })
        }
        if ((bases[id]?.revision ?: -1) <= receipt.revision) {
            activities().save(BookingBase(attempt.scope,id,receipt.current.date,receipt.revision,
                agreed?.let { Json.encodeToString(SyncedBooking.serializer(),it) },null))
        }
        if (part.getBoolean("complete")) sync().resolve("entry/$id",part.getString("saves").split(',').toSet(),
            attempt.operation,queue)
    }
    guard()
}
