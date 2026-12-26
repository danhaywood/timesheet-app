package com.danhaywood.timesheetapp

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.room.withTransaction
import androidx.work.*
import java.time.LocalDate
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

internal fun SyncState.edited(now: Long) = copy(sequence = sequence + 1, due = now + 30_000)
internal fun SyncState.resumeDue(now: Long, pending: Boolean) =
    pending || completeAt == null || now - completeAt > 300_000 || now < completeAt
internal val SyncState.wakeAt: Long? get() = if (review || reconnect) null else listOfNotNull(due,retryAt).maxOrNull()

internal interface Wakeups {
    fun periodic()
    fun schedule(at: Long, delay: Long)
    fun connected(): Boolean
}

private class AndroidWakeups(private val context: Context) : Wakeups {
    private val work get() = WorkManager.getInstance(context)
    private val network = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
    override fun connected(): Boolean {
        val manager = context.getSystemService(ConnectivityManager::class.java)
        return manager.getNetworkCapabilities(manager.activeNetwork)?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
    }

    override fun periodic() {
        val request = PeriodicWorkRequestBuilder<TimesheetWorker>(1,TimeUnit.HOURS)
            .setInitialDelay(1,TimeUnit.HOURS).setConstraints(network)
            .setInputData(workDataOf("periodic" to true)).build()
        work.enqueueUniquePeriodicWork("timesheet-hourly",ExistingPeriodicWorkPolicy.KEEP,request)
    }

    override fun schedule(at: Long, delay: Long) {
        // A superseded wakeup checks Room and exits. Never cancel a running upload.
        val request = OneTimeWorkRequestBuilder<TimesheetWorker>().setConstraints(network)
            .setInitialDelay(delay,TimeUnit.MILLISECONDS).build()
        work.enqueueUniqueWork("timesheet-due-$at",ExistingWorkPolicy.KEEP,request)
    }
}

class TimesheetWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context,params) {
    override suspend fun doWork(): Result = try {
        val service = SyncRuntime.get(applicationContext)
        if (service.wake(inputData.getBoolean("periodic",false))) Result.success() else Result.retry()
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        Result.retry()
    }
}

// The application process owns Room and the exchange. A screen only lends its editing guard.
internal class SyncRuntime(
    val sync: SyncCoordinator,
    private val wakeups: Wakeups,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
) {
    private val recovery = CoroutineExceptionHandler { _, _ ->
        // A storage failure can also prevent recording a retry. Keep the UI usable.
        runCatching { wakeups.schedule(sync.now() + 60_000,60_000) }
    }
    val db get() = sync.db
    val offline = MutableStateFlow(false)
    private var foreground by androidx.compose.runtime.mutableStateOf(false)
    private var observer: Job? = null
    private var transition: Job? = null
    private var timer: Job? = null
    private var attached: WorkingTimeline? = null

    companion object {
        private var instance: SyncRuntime? = null
        @Synchronized fun get(context: Context): SyncRuntime {
            val app = context.applicationContext
            return instance ?: SyncRuntime(SyncCoordinator(
                TimesheetDatabase.open(app,"timesheet-identity.db"),
                ConnectionFile(app.noBackupFilesDir.resolve("backend-connection")),ServeTransport
            ),AndroidWakeups(app)).also { instance = it }
        }
    }

    fun attach(screen: WorkingTimeline) {
        attached = screen
        sync.safe = { screen.syncSafe() && screen.connection?.checking != true &&
            (!foreground || screen.connection?.preview?.server != true) && screen.connection?.candidate == null }
        observer?.cancel()
        observer = scope.launch(recovery) {
            combine(db.status().observe(), sync.running, snapshotFlow { sync.safe() && screen.connection?.bound == true }) {
                state,running,ready -> state to (ready && !running)
            }.collect { (state,ready) ->
                if (sync.eligible() && !sync.running.value) {
                    offline.value = !wakeups.connected()
                    wakeups.periodic()
                    arm(state ?: db.syncState(),ready)
                }
            }
        }
    }

    fun detach(screen: WorkingTimeline) {
        if (attached !== screen) return
        attached = null
        transition?.cancel()
        observer?.cancel()
        timer?.cancel()
        sync.safe = { true }
    }

    fun visibility(visible: Boolean) {
        foreground = visible
        timer?.cancel()
        transition?.cancel()
        transition = scope.launch(recovery) {
            if (visible) snapshotFlow { attached?.day != null && attached?.connection?.updating == false }.first { it }
            if (!sync.eligible()) return@launch
            offline.value = !wakeups.connected()
            wakeups.periodic()
            val next = db.withTransaction {
                val state = db.syncState()
                val pending = db.pending().head() != null
                val now = sync.now()
                val prompt = if (visible) state.resumeDue(now,pending) else pending
                if (prompt && !state.reconnect && !state.review) {
                    state.copy(due = now).also { db.status().save(it) }
                } else state
            }
            arm(next)
        }
    }

    private fun arm(state: SyncState, ready: Boolean = true) {
        timer?.cancel()
        val at = state.wakeAt ?: return
        val wait = (at - sync.now()).coerceAtLeast(0)
        wakeups.schedule(at,wait)
        if (foreground && ready) timer = scope.launch(recovery) {
            delay(wait)
            // Keep the pass separate from its replaceable timer.
            scope.launch(recovery) {
                offline.value = !wakeups.connected()
                if (!offline.value && sync.safe()) wake(false)
            }
        }
    }

    suspend fun wake(periodic: Boolean, date: LocalDate = LocalDate.now()): Boolean {
        if (!sync.eligible()) return true
        val state = db.syncState()
        if (state.review || state.reconnect) return true
        val at = state.wakeAt
        if (at == null && !periodic) return true
        if (at != null && at > sync.now()) {
            wakeups.schedule(at,(at - sync.now()).coerceAtLeast(0))
            return true
        }
        if (!sync.safe()) return false
        offline.value = !wakeups.connected()
        if (offline.value) return false
        return try {
            sync.request(date)
            val next = db.syncState().wakeAt
            if (next != null) wakeups.schedule(next,(next - sync.now()).coerceAtLeast(0))
            true
        } catch (_: SyncDeferred) {
            false
        }
    }
}
