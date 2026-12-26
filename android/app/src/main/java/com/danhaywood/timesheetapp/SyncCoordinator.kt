package com.danhaywood.timesheetapp

import androidx.room.withTransaction
import java.time.LocalDate
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONArray
import org.json.JSONObject

internal class SyncDeferred : Exception()

internal class SyncCoordinator(
    val db: TimesheetDatabase,
    val settings: ConnectionSettings,
    private val transport: MobileTransport,
    val now: () -> Long = System::currentTimeMillis
) {
    private val mutex = Mutex()
    private var active: CompletableDeferred<RefreshStatus>? = null
    val running = MutableStateFlow(false)
    @Volatile var safe: () -> Boolean = { true }

    // Serialize invalidation with Room commits, never with a network wait.
    suspend fun bind(binding: Binding?) {
        db.withTransaction {
            val prior = db.syncState()
            db.status().save(prior.copy(generation = prior.generation + 1, reconnect = binding == null,
                due = if (binding != null && prior.reconnect) now() + 30_000 else prior.due,
                retryAt = null, failures = 0, failure = null))
        }
        settings.write(binding)
    }

    suspend fun eligible(): Boolean {
        val association = db.association().read() ?: return false
        return db.installation().read().state == SetupState.Installed &&
            settings.read() == Binding(association.origin,association.owner)
    }

    suspend fun request(date: LocalDate, manual: Boolean = false,
        ready: () -> Boolean = { true }, applying: () -> Unit = {}): RefreshStatus {
        val result = CompletableDeferred<RefreshStatus>()
        val existing = mutex.withLock {
            active.also { if (it == null) { active = result; running.value = true } }
        }
        if (existing != null) return existing.await()
        try {
            val outcome = exchange(date,manual,ready,applying)
            result.complete(outcome)
            return outcome
        } catch (e: Throwable) {
            result.completeExceptionally(e)
            throw e
        } finally {
            withContext(NonCancellable) {
                mutex.withLock { active = null; running.value = false }
            }
        }
    }

    private suspend fun exchange(date: LocalDate, manual: Boolean,
        ready: () -> Boolean, applying: () -> Unit): RefreshStatus {
        val initial = db.syncState()
        val binding = settings.read() ?: return RefreshStatus.Disconnected
        if (!manual && (!eligible() || initial.review || initial.reconnect)) return RefreshStatus.Disconnected
        suspend fun guard() {
            currentCoroutineContext().ensureActive()
            val current = db.syncState()
            if (initial.generation != current.generation || initial.scope != current.scope ||
                !safe() || !ready() || settings.read() != binding) throw SyncDeferred()
        }
        val sync = CatalogueSync(db,transport,::guard)
        var snapshot: CatalogueDownload? = null
        val outcome = try {
            guard()
            val owner = RoomDayStore(db).installedOwner()
            require(binding.ownerId == owner.id && db.identities().ownerIds() == listOf(owner.id))
            val download = downloadCatalogue(binding.origin,owner,transport)
            guard()
            applying()
            db.withTransaction {
                guard()
                val state = db.syncState()
                db.status().save(state.copy(failure = "Sync interrupted", due = state.due ?: now()))
            }
            snapshot = download
            val review = sync.exchange(download,date)
            if (review == null) RefreshStatus.Complete(sync.report) else RefreshStatus.Review(review)
        } catch (e: CancellationException) {
            throw e
        } catch (e: SyncDeferred) {
            throw e
        } catch (e: Exception) {
            val reason = (e as? CheckException)?.reason
            val message = reason?.message ?: "Could not verify sync. Check the connection and storage."
            val reconnect = reason in listOf(CheckFailure.Identity,CheckFailure.Denied,CheckFailure.WrongOwner)
            db.withTransaction {
                guard()
                val state = db.syncState()
                val wait = (60_000L shl state.failures.coerceAtMost(6)).coerceAtMost(3_600_000L)
                val progress = state.progress(sync,snapshot,now())
                db.status().save(progress.copy(failure = message,reconnect = reconnect,
                    failures = state.failures + 1,retryAt = if (reconnect) null else now() + wait))
            }
            return RefreshStatus.Failed(message,if (snapshot == null) null else sync.report)
        }
        db.withTransaction {
            guard()
            val state = db.syncState()
            val review = outcome is RefreshStatus.Review
            val next = if (review) state else state.progress(sync,snapshot,now())
            db.status().save(next.copy(review = review, reconnect = false,
                failure = if (review) "Review the server history" else sync.report.activities?.let {
                    if (it.finished) null else it.status
                }, retryAt = null, failures = 0,
                due = if (state.sequence == initial.sequence) null else state.due))
        }
        return outcome
    }

    private fun SyncState.progress(sync: CatalogueSync, snapshot: CatalogueDownload?, time: Long): SyncState {
        val activity = sync.report.activities
        val done = activity?.finished == true
        val issues = held().toMutableMap()
        if (activity != null) issues.keys.removeAll { !it.startsWith("entry/") }
        if (done) issues.clear()
        issues.putAll(sync.report.held)
        activity?.let { issues.putAll(it.report.held) }
        return copy(catalogueAt = if (activity != null) time else catalogueAt,
            activitiesAt = if (done) time else activitiesAt,
            completeAt = if (done && sync.complete) time else completeAt,
            catalogueWrites = sync.lastDownload?.writable ?: snapshot?.writable ?: catalogueWrites,
            activityWrites = activity?.writable ?: activityWrites,
            reasons = JSONObject(issues.toMap()).toString(),
            warnings = if (done) JSONArray(activity!!.warnings.toList()).toString() else warnings)
    }
}
