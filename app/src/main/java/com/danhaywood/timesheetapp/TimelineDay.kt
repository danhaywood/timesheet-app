package com.danhaywood.timesheetapp

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

internal enum class DragPart { Move, Start, End }

internal fun Allocation.drag(part: DragPart, axis: TimeAxis, dy: Float): Allocation {
    val nextStart = axis.snap(start, dy)
    return when (part) {
        DragPart.Start -> copy(start = nextStart)
        DragPart.End -> copy(end = axis.snap(end, dy))
        DragPart.Move -> copy(start = nextStart, end = nextStart + (end - start))
    }
}

internal class TimelineDay {
    var entries by mutableStateOf(SampleDay.entries)
        private set

    fun problem(candidate: Allocation): String? {
        val (_, start, end) = candidate
        if (start < SampleDay.start || end > SampleDay.end) return "Outside ${time(SampleDay.start)}–${time(SampleDay.end)}"
        if (end - start < SampleDay.interval) return "Minimum 15 minutes"
        if (start % SampleDay.interval != 0 || end % SampleDay.interval != 0) return "Use quarter-hours"
        val conflict = entries.firstOrNull {
            it.id != candidate.id && it.start < end && start < it.end
        }
        return conflict?.let { "Overlaps ${it.project.name}" }
    }

    /** Insert or replace by stable identity, validating again at release. */
    fun save(candidate: Allocation): String? {
        problem(candidate)?.let { return it }
        entries = (entries.filterNot { it.id == candidate.id } + candidate).sortedBy { it.start }
        return null
    }

    fun delete(entry: Allocation) {
        entries = entries.filterNot { it.id == entry.id }
    }
}
