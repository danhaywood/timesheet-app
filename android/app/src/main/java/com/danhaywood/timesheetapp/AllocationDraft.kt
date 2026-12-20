package com.danhaywood.timesheetapp

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlin.math.roundToInt

/** Bounds belong to the original edit, even after the draft moves. */
internal class AllocationDraft(val original: Allocation, entries: List<Allocation>) {
    val lower = entries.lastOrNull { it.end <= original.start }?.end
        ?: maxOf(GridHours.start, original.start - 120)
    val upper = entries.firstOrNull { it.start >= original.end }?.start
        ?: minOf(GridHours.end, original.end + 120)
    val slots = (upper - lower) / GridHours.interval
    var value by mutableStateOf(original)
        private set
    var problem by mutableStateOf<String?>(null)

    fun change(next: Allocation) {
        value = next
        problem = null
    }

    fun adjust(start: Boolean, minute: Float) {
        val step = GridHours.interval
        val snapped = (minute / step).roundToInt() * step
        change(if (start) value.copy(start = snapped.coerceIn(lower, value.end - step))
            else value.copy(end = snapped.coerceIn(value.start + step, upper)))
    }

    fun rebind(projects: List<Project>, entries: List<Allocation>): AllocationDraft {
        val current = entries.single { it.id == original.id }
        return AllocationDraft(current, entries).also { draft ->
            draft.change(value.copy(project = projects.single { it.id == value.project.id }))
        }
    }
}
