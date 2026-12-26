package com.danhaywood.timesheetapp

import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import timesheet.shared.*

internal class ActivitySync(
    private val db: TimesheetDatabase, private val transport: MobileTransport,
    private val guard: suspend () -> Unit
) {
    val report = SyncReport()
    var status = "Activity sync interrupted. Retry sync."
        private set
    var finished = false
        private set
    var writable: Boolean? = null
        private set
    val warnings = linkedSetOf<String>()
    private val skip = mutableMapOf<String,String>()
    private val conflicts = mutableSetOf<String>()

    private fun include(step: SyncReport) {
        report.downloads += step.downloads
        report.merges += step.merges
        report.corrections += step.corrections
        report.held.clear()
        report.held.putAll(step.held)
    }

    private suspend fun read(identity: CatalogueIdentity, cursor: String?): ActivityPage {
        guard()
        val query = ActivityRead(identity,cursor)
        val bytes = transport.read(identity.origin,query.body())
        // Expired cursors are GraphQL execution errors. Never reset on a malformed page.
        val decoded = withContext(Dispatchers.Default) {
            if (cursor != null && JSONObject(bytes.decodeToString()).has("errors")) null else query.decode(bytes)
        }
        return decoded ?: read(identity,null)
    }

    private suspend fun deliver(identity: CatalogueIdentity, attempt: BookingAttempt) {
        check(attempt.scope == identity.scopeKey())
        val ids = attempt.command().affected().map { "entry/$it" }
        for (id in ids) report.held[id] = "Awaiting a verified activity reply"
        guard()
        val write = ActivityWrite.restore(attempt.envelope)
        val receipt = write.decode(transport.read(identity.origin,write.body()))
        db.finishBooking(attempt,receipt,guard)
        for (id in ids) {
            report.held.remove(id)
            if (receipt.accepted) report.uploads += id
            else if (receipt.status != "conflict" || !conflicts.add(id))
                skip[id] = "Activity " + receipt.status + ". Review and retry."
        }
    }

    suspend fun run(download: CatalogueDownload, date: LocalDate) {
        val id = download.identity
        val scope = id.scopeKey()
        guard()
        require(db.association().read()?.identity() == id)
        val supported = readMobileWeek(id.origin,setOf(id.ownerId),date,transport) {
            it.owner.active && it.owner.recordsTimes && it.owner.wholeMinutes == download.owner.wholeMinutes &&
                it.owner.incrementSeconds == download.owner.incrementSeconds
        }
        if (!supported) {
            status = "Unsupported activity recording policy"
            return
        }
        var budget = db.pending().all().sumOf { it.bookingIds().size } * 3 + 1
        val visited = mutableSetOf<String>()
        while (true) {
            val cursor = db.activities().feed(scope)?.cursor
            val page = try { read(id,cursor) } catch (e: CheckException) {
                if (e.reason != CheckFailure.Denied) throw e
                status = "Activity sync unavailable. Check server support and access."
                return
            }
            check(visited.add(page.cursor))
            writable = page.writable
            // Check current permission before replay. Compare only after the exact
            // receipt has been recovered, even if the page includes later web work.
            val frozen = db.activities().uncertain().filter { it.scope == scope }
            if (page.writable) for (attempt in frozen) deliver(id,attempt)
            include(db.receiveActivities(download,cursor,page,guard))
            if (page.more || page.writable && frozen.isNotEmpty()) continue
            val step = SyncReport()
            val attempt = db.freezeBooking(download,page.writable && budget > 0,skip,step,guard)
            include(step)
            if (attempt == null) {
                finished = budget > 0
                status = if (budget <= 0) "More work remains. Retry sync."
                    else if (page.writable) "Activities" else "Activities · Read only"
                break
            }
            budget--
            deliver(id,attempt)
        }
        val clients = db.projects().clients().associateBy { it.id }
        val projects = db.projects().projects().associateBy { it.id }
        for ((day,rows) in db.activities().local().groupBy { it.date }) {
            if (bookingLanes(rows.mapNotNull { it.booking() }).values.any { it.overlaps })
                warnings += "$day · Overlapping bookings"
            for (row in rows) {
                val project = projects.getValue(row.projectId)
                if (clients[project.clientId]?.ticketPolicy == "ITEMISED" && row.ticketNumbers.readNumbers().size != 1)
                    warnings += "$day · ${project.code} · Check tickets · ${row.id}"
            }
        }
    }
}
