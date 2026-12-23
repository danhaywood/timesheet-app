package com.danhaywood.timesheetapp

import androidx.compose.runtime.*
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.temporal.TemporalAdjusters
import kotlinx.coroutines.*

internal data class ServerActivity(val row: AllocationRow, val project: ProjectRow) {
    val onGrid = row.unscheduledSeconds == null && row.start >= GridHours.start && row.end <= GridHours.end
    val period = if (row.unscheduledSeconds != null) "Unscheduled" else time(row.start) + "–" + time(row.end)
    val duration = durationLabel(row.unscheduledSeconds?.div(60)?.toInt() ?: (row.end - row.start))
    val title = "${project.code} · $period · $duration"
    val tickets = row.ticketNumbers.readNumbers().joinToString(", ")
}

internal data class PreviewWeek(
    val binding: Binding, val monday: LocalDate, val week: AndroidWeek, val fetched: LocalDateTime
) {
    private val projects = week.projects.associateBy { it.id }
    fun activities(date: LocalDate) = week.days.single { it.date == date.toString() }.entries.map {
        ServerActivity(it, projects.getValue(it.projectId))
    }
}

// Owned by the connection in the activity ViewModel. No preview rows enter the day store.
internal class WeekPreview(
    private val scope: CoroutineScope,
    private val ownerIds: suspend () -> List<String>,
    private val transport: MobileTransport
) {
    private var binding: Binding? = null
    private var monday: LocalDate? = null
    private var request: Job? = null
    private var generation = 0
    var server by mutableStateOf(false)
        private set
    var cached by mutableStateOf<PreviewWeek?>(null)
        private set
    var failure by mutableStateOf<CheckFailure?>(null)
        private set

    fun bind(value: Binding?) {
        if (binding != value || value == null) {
            local()
            cached = null
            binding = value
        }
    }

    fun invalidate() {
        local()
        cached = null
    }

    fun local() {
        generation++
        request?.cancel()
        request = null
        monday = null
        failure = null
        server = false
    }

    fun show(date: LocalDate, refresh: Boolean = false) {
        val verified = binding ?: return
        val start = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        if (server && monday == start && !refresh) return
        val current = ++generation
        request?.cancel()
        monday = start
        server = true
        failure = null
        if (!refresh && cached?.monday == start && cached?.binding == verified) return
        cached = null
        request = scope.launch {
            try {
                val ids = ownerIds().toSet() + verified.ownerId
                val week = readMobileWeek(verified.origin, ids, start, transport, ::mapAndroidWeek)
                if (generation == current) cached = PreviewWeek(verified, start, week, LocalDateTime.now())
            } catch (e: CancellationException) {
                throw e
            } catch (e: CheckException) {
                if (generation == current) failure = e.reason
            } catch (_: Exception) {
                if (generation == current) failure = CheckFailure.Storage
            }
        }
    }
}
