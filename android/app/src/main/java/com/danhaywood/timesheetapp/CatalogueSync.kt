package com.danhaywood.timesheetapp

import androidx.room.withTransaction
import timesheet.shared.CatalogueDecision
import timesheet.shared.CatalogueWriteRequest

// Keep only committed progress visible when a later transaction or verification read fails.
internal class CatalogueSync(
    private val db: TimesheetDatabase,
    private val transport: MobileTransport,
    private val guard: suspend () -> Unit
) {
    val report = SyncReport()
    private val blocked = mutableMapOf<String, String>()
    private val tried = mutableSetOf<String>()

    private fun include(step: SyncReport) {
        report.downloads += step.downloads
        report.corrections += step.corrections
        report.merges += step.merges
        report.held.clear()
        report.held.putAll(step.held)
    }

    // The initial complete snapshot authorises this pass. Each write is followed by a
    // fresh read so dependent commands use the server's accepted parent version.
    suspend fun run(initial: CatalogueDownload): AssociationReview? {
        var snapshot = initial
        var budget = initial.generations.size + db.pending().all().sumOf { it.edit().targets.size } * 2 + 1
        while (true) {
            guard()
            val review = db.withTransaction { db.compare(snapshot) }
            when (review.plan.decision) {
                CatalogueDecision.RECONNECT -> throw CheckException(CheckFailure.WrongOwner)
                CatalogueDecision.CONFIRM_FIRST_ASSOCIATION -> return review
                CatalogueDecision.REVIEW -> {
                    return review.copy(recoveryBlocked = db.association().read()?.restore == snapshot.identity.restoreId)
                }
                CatalogueDecision.READY -> Unit
            }
            val uncertain = db.sync().uncertain().firstOrNull {
                val c = it.command()
                c.restoreId == snapshot.identity.restoreId && c.datasetId == snapshot.identity.datasetId &&
                    c.ownerId == snapshot.identity.ownerId
            }
            val step = SyncReport()
            guard()
            val attempt = if (snapshot.writable && uncertain != null) uncertain else {
                val command = db.reconcilePass(snapshot,step,blocked,budget > 0)
                include(step)
                command ?: return null
            }
            check(snapshot.writable && budget-- > 0)
            val command = attempt.command()
            val request = CatalogueWriteRequest(command)
            guard()
            report.held[attempt.record] = "Awaiting a verified reply. Retry sync."
            val receipt = request.decode(transport.read(initial.identity.origin,request.body()))
            guard()
            db.finish(attempt,receipt)
            report.held.remove(attempt.record)
            if (receipt.accepted) {
                report.uploads += attempt.record
                blocked.remove(attempt.record)
            } else if (receipt.status != "CONFLICT" || !tried.add(attempt.record)) {
                blocked[attempt.record] = receipt.reason ?: "Rejected"
            }
            guard()
            snapshot = downloadCatalogue(initial.identity.origin, initial.owner, transport)
        }
    }
}
