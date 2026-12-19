package com.danhaywood.timesheetapp

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import kotlin.math.abs

/** One gesture owner spans the independently scrolling palette and timeline. */
internal class TimelineGestures(val day: TimelineDay) {
    val paletteScroll = ScrollState(0)
    var origin = Offset.Zero
    var lane = Rect.Zero
    val projects = mutableMapOf<Project, Rect>()
    val handles = mutableMapOf<DragPart, Rect>()

    var moving by mutableStateOf(false)
    var selected by mutableStateOf<Allocation?>(null)
    var editing by mutableStateOf<Allocation?>(null)
    var preview by mutableStateOf<Allocation?>(null)
    var message by mutableStateOf<String?>(null)

    fun dismiss() {
        moving = false
        selected = null
        preview = null
        message = null
    }

    fun edit(entry: Allocation) {
        dismiss()
        editing = entry
    }

    fun select(entry: Allocation) {
        message = null
        selected = entry
    }

    fun show(candidate: Allocation?) {
        preview = candidate
        message = candidate?.let(day::problem)
    }

    fun release() {
        val candidate = preview ?: return
        preview = null
        message = day.save(candidate)
        if (message == null) selected = candidate
    }
}

private suspend fun AwaitPointerEventScope.nextChange(id: PointerId): PointerInputChange? {
    val event = awaitPointerEvent(PointerEventPass.Initial)
    return event.changes.singleOrNull()?.takeIf { it.id == id && !it.isConsumed }
}

internal fun Modifier.timelineGestures(
    gestures: TimelineGestures,
    axis: TimeAxis,
    scroll: ScrollState
) = onGloballyPositioned { gestures.origin = it.positionInRoot() }
    .pointerInput(gestures, scroll, axis.slotPx, axis.insetPx) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            val start = gestures.origin + down.position
            val lane = gestures.lane
            val project = gestures.projects.entries.firstOrNull { start in it.value }?.key
            val handle = gestures.selected?.let {
                gestures.handles.entries.firstOrNull { start in it.value }?.key
            }
            val slot = axis.slotAt(start.y - lane.top, scroll.value)
            val entry = if (handle != null) gestures.selected else gestures.day.entries.find {
                start in lane && slot != null && slot >= it.start && slot < it.end
            }
            val slop = viewConfiguration.touchSlop
            var change = down
            gestures.message = null
            if (project != null) {
                gestures.dismiss()
                // Let a vertical gesture scroll the palette before a horizontal drag wins.
                do {
                    change = nextChange(down.id) ?: return@awaitEachGesture
                    if (!change.pressed) return@awaitEachGesture
                    val delta = change.position - down.position
                    if (delta.x < -slop) break
                    if (gestures.paletteScroll.maxValue > 0 && abs(delta.y) > slop) {
                        return@awaitEachGesture
                    }
                } while (true)
            } else if (handle == null) {
                if (entry == null) {
                    gestures.dismiss()
                    return@awaitEachGesture
                }
                // Until the timeout or a tap, leave movement to verticalScroll.
                val finished = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                    while (true) {
                        val next = nextChange(down.id) ?: break
                        if ((next.position - down.position).getDistance() > slop) break
                        if (!next.pressed) {
                            gestures.edit(entry)
                            next.consume()
                            break
                        }
                    }
                    true
                }
                if (finished != null) return@awaitEachGesture
                gestures.select(entry)
                gestures.moving = true
            }

            val newEntry = project?.let { Allocation(it, 0, 0) }
            var dragging = project != null
            try {
                while (true) {
                    change.consume()
                    val delta = change.position - down.position
                    if (delta.getDistance() > slop) dragging = true
                    if (dragging) {
                        val point = gestures.origin + change.position
                        val candidate = when {
                            point !in lane -> null
                            newEntry != null -> axis.slotAt(point.y - lane.top, scroll.value)?.let {
                                newEntry.copy(start = it, end = it + SampleDay.interval)
                            }
                            else -> entry?.drag(handle ?: DragPart.Move, axis, delta.y)
                        }
                        gestures.show(candidate)
                    }
                    if (!change.pressed) {
                        gestures.release()
                        break
                    }
                    change = nextChange(down.id) ?: break
                }
            } finally {
                gestures.moving = false
                gestures.preview = null
            }
        }
    }
