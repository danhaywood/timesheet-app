package com.danhaywood.timesheetapp

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.time.Clock
import java.time.LocalDate
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first

internal enum class StorageStatus { Loading, Ready, Saving, ReadFailed, SaveFailed, Refreshed }

private data class Edit(val before: DaySnapshot, val next: List<Allocation>, val undo: Boolean)

/** Main-thread state retained for the activity lifetime. Only the store performs I/O. */
internal class WorkingTimeline(
    private val store: DayStore,
    private val scope: CoroutineScope,
    private val clock: () -> Clock = { Clock.systemDefaultZone() }
) {
    var today by mutableStateOf(LocalDate.now(clock()))
        private set
    var date by mutableStateOf(today)
        private set
    var day by mutableStateOf<TimelineDay?>(null)
        private set
    var status by mutableStateOf(StorageStatus.Loading)
        private set
    val editable get() = status == StorageStatus.Ready || status == StorageStatus.Refreshed
    val canNavigate get() = pending == null

    private var pending by mutableStateOf<Edit?>(null)
    private var observation: Job? = null
    private var active = false

    fun refreshToday() {
        today = LocalDate.now(clock())
    }

    fun start() {
        active = true
        refreshToday()
        if (pending == null && status != StorageStatus.ReadFailed) observe()
    }

    fun stop() {
        active = false
        observation?.cancel()
    }

    fun select(target: LocalDate) {
        if (!canNavigate || date == target) return
        date = target
        day = null
        status = StorageStatus.Loading
        observe()
    }

    private fun snapshot() = day?.let { DaySnapshot(date, it.projects, it.entries) }

    private fun observe() {
        observation?.cancel()
        if (!active) return
        val selected = date
        observation = scope.launch {
            try {
                store.observe(selected).collect { result ->
                    ensureActive()
                    if (result.date == date && pending == null) {
                        if (result != snapshot()) replace(result)
                        else if (status == StorageStatus.Loading) status = StorageStatus.Ready
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                ensureActive()
                status = StorageStatus.ReadFailed
            }
        }
    }

    private fun replace(result: DaySnapshot) {
        val refreshed = day?.refreshed(result)
        if (refreshed != null) {
            day = refreshed
            status = StorageStatus.Ready
            return
        }
        status = if (day == null) StorageStatus.Ready else StorageStatus.Refreshed
        day = TimelineDay(result.entries, result.projects, ::submit)
    }

    private fun submit(source: TimelineDay, next: List<Allocation>, undo: Boolean): Boolean {
        if (!editable || source !== day || pending != null) return false
        write(Edit(checkNotNull(snapshot()), next, undo))
        return true
    }

    private fun write(edit: Edit) {
        observation?.cancel()
        pending = edit
        status = StorageStatus.Saving
        scope.launch {
            try {
                if (edit.undo) store.restore(edit.before, edit.next)
                else store.save(edit.before, edit.next)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                reconcile(edit)
                return@launch
            }
            committed(edit)
        }
    }

    private fun committed(edit: Edit) {
        checkNotNull(day).publish(edit.next, edit.undo)
        pending = null
        status = StorageStatus.Ready
        observe()
    }

    // Even a thrown write might have committed. Keep the date locked until a read resolves it.
    private suspend fun reconcile(edit: Edit) {
        val actual = try {
            store.observe(edit.before.date).first { it.date == edit.before.date }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            status = StorageStatus.ReadFailed
            return
        }
        when (actual) {
            edit.before.copy(entries = edit.next) -> committed(edit)
            edit.before -> status = StorageStatus.SaveFailed
            else -> {
                pending = null
                replace(actual)
                observe()
            }
        }
    }

    fun retry() {
        val edit = pending
        when (status) {
            StorageStatus.SaveFailed -> write(checkNotNull(edit))
            StorageStatus.ReadFailed -> {
                status = StorageStatus.Loading
                if (edit == null) observe() else scope.launch { reconcile(edit) }
            }
            else -> Unit
        }
    }

    fun discard() {
        if (status != StorageStatus.SaveFailed) return
        pending = null
        status = StorageStatus.Ready
        observe()
    }
}
