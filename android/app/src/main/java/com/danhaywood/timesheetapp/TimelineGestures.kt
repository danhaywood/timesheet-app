package com.danhaywood.timesheetapp

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.runtime.withFrameNanos
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.launch
import kotlin.math.abs
import androidx.compose.ui.unit.dp

/** One gesture owner spans the independently scrolling palette and timeline. */
internal class TimelineGestures(
    val day: TimelineDay,
    private val screen: WorkingTimeline?,
    val paletteScroll: ScrollState
) {
    val editable get() = screen?.editable != false
    val canManage get() = screen?.canManage == true && editing == null
    fun openProjects() = screen?.openProjects() ?: Unit
    var touching by mutableStateOf(false)
    var pressedProject by mutableStateOf<Project?>(null)
    fun editProject(project: Project) = screen?.editPaletteProject(project) == true
    var screenOrigin = Offset.Zero
    var grid = Rect.Zero
    var range by mutableStateOf<TimeRange?>(null)
        private set
    private var anchor: Int? = null
    val gap get() = anchor?.let(day::gap)
    var handover by mutableStateOf<Handover?>(null)
    val sharedHandles = mutableMapOf<Handover, Rect>()

    val lanes by derivedStateOf {
        bookingLanes(day.entries.map { it.booking() } + day.context.hidden.mapNotNull { it.booking() })
    }

    data class Choice(val range: TimeRange, val entry: Allocation? = null)
    var choices by mutableStateOf<List<Choice>>(emptyList())
    var boundaryOptions by mutableStateOf<List<Handover>>(emptyList())
    var chosenBoundary by mutableStateOf<Handover?>(null)

    fun hits(slot: Int, axis: TimeAxis, y: Float, radius: Float, x: Float, width: Int, strip: Int,
        touch: Float): List<Choice> {
        val options = day.entries.filter { entry ->
            val place = lanes.getValue(entry.id.toString())
            if (place.overlaps) {
                place.hit(x, y, width, strip, axis.y(entry.start), axis.y(entry.end), touch)
            } else axis.y(entry.start) < y + radius && axis.y(entry.end) > y - radius ||
                slot in entry.start until entry.end
        }.map { Choice(TimeRange(it.start, it.end), it) }
        val free = (GridHours.start until GridHours.end step GridHours.interval).filter { minute ->
            (minute == slot || radius > 0 && axis.y(minute) < y + radius &&
                axis.y(minute + GridHours.interval) > y - radius) &&
                day.entries.none { minute in it.start until it.end } && minute >= day.context.firstFree
        }.map { Choice(TimeRange(it, it + GridHours.interval)) }
        return (options + free).sortedWith(compareBy({ it.range.start }, { it.entry?.id.toString() }))
    }

    fun tap(slot: Int, options: List<Choice>) {
        if (options.size > 1) {
            dismiss(keepRange = true)
            choices = options
        } else {
            val entry = options.singleOrNull()?.entry
            if (entry == null) tapSlot(slot) else edit(entry)
        }
    }

    fun tapSlot(slot: Int) {
        dismiss(keepRange = true)
        val candidate = TimeRange.slots(anchor ?: slot, slot)
        if (candidate == range) return dismiss()
        message = day.problem(candidate)
        if (message == null) {
            if (anchor == null) anchor = slot
            range = candidate
        }
    }

    fun fillGap() {
        val bounded = gap ?: return
        message = null
        range = bounded
    }

    fun assign(project: Project) {
        val target = range ?: return
        message = day.save(Allocation(project, target.start, target.end))
        if (message == null) dismiss()
    }

    fun neighbours(entry: Allocation): List<Handover> = day.entries.mapNotNull {
        when {
            it.end == entry.start -> Handover(it, entry, entry.start)
            it.start == entry.end -> Handover(entry, it, entry.end)
            else -> null
        }
    }

    fun boundaries(entry: Allocation) = neighbours(entry).groupBy { it.at }.values.map { group ->
        group.firstOrNull { it == chosenBoundary } ?: group.first()
    }

    var origin = Offset.Zero
    var lane = Rect.Zero
    val projects = mutableMapOf<Project, Rect>()
    val handles = mutableMapOf<DragPart, Rect>()

    var moving by mutableStateOf(false)
    var selected by mutableStateOf<Allocation?>(null)
    val editing get() = day.editor
    var preview by mutableStateOf<Allocation?>(null)
    var message by mutableStateOf<String?>(null)

    fun dismiss(keepRange: Boolean = false) {
        if (!keepRange) {
            anchor = null
            range = null
        }
        choices = emptyList()
        boundaryOptions = emptyList()
        chosenBoundary = null
        handover = null
        sharedHandles.clear()
        moving = false
        selected = null
        preview = null
        message = null
    }

    fun edit(entry: Allocation) {
        dismiss()
        day.editor = AllocationDraft(entry, day.entries)
    }

    fun select(entry: Allocation) {
        dismiss()
        selected = entry
    }

    fun show(candidate: Allocation?) {
        preview = candidate
        message = candidate?.let(day::problem)
    }

    fun release(resizing: Boolean = false) {
        handover?.let {
            val error = day.save(it)
            dismiss()
            message = error
            return
        }
        val candidate = preview ?: return
        preview = null
        message = day.save(candidate)
        if (message == null) {
            if (resizing) dismiss() else selected = candidate
        }
    }
}

private suspend fun AwaitPointerEventScope.nextChange(id: PointerId): PointerInputChange? {
    val event = awaitPointerEvent(PointerEventPass.Initial)
    return event.changes.singleOrNull()?.takeIf { it.id == id && !it.isConsumed }
}

internal class TimelineZoom(
    private val minimumPx: Float,
    private val insetPx: Int,
    private val preferences: android.content.SharedPreferences? = null
) {
    var factor by mutableStateOf(preferences?.getFloat("zoom", 1f)?.takeIf { it in Zoom.range } ?: 1f)
        private set
    var axis by mutableStateOf(TimeAxis(minimumPx * 2 * factor, insetPx))
        private set
    var scroll by mutableStateOf(ScrollState(axis.initialScroll))
        private set

    // Several slider events can arrive before the replacement scroll state is measured.
    private var slideAnchor: TimeAnchor? = null
    private var slideHeight = 0

    fun slide(value: Float) {
        if (slideAnchor == null) slideHeight = scroll.viewportSize
        val centre = slideHeight / 2f
        val anchor = slideAnchor ?: axis.anchor(scroll.value, centre)
        slideAnchor = anchor
        change(value, centre, anchor, slideHeight)
    }

    fun finishSlide() {
        slideAnchor = null
    }

    fun change(
        value: Float,
        focus: Float = scroll.viewportSize / 2f,
        anchor: TimeAnchor = axis.anchor(scroll.value, focus),
        viewport: Int = scroll.viewportSize
    ) {
        val next = Zoom.limit(value)
        if (factor != next) preferences?.edit()?.putFloat("zoom", next)?.apply()
        factor = next
        axis = TimeAxis(minimumPx * 2 * factor, insetPx)
        scroll = ScrollState(anchor.scrollOn(axis, focus, viewport))
    }
}

// Observe before the edit handler and verticalScroll, even when a swipe is already underway.
internal fun Modifier.gridZoom(gestures: TimelineGestures, zoom: TimelineZoom) =
    onGloballyPositioned { gestures.screenOrigin = it.positionInRoot() }
    .pointerInput(gestures, zoom) {
        var lastTap: PointerInputChange? = null
        awaitEachGesture {
            val down = awaitFirstDown(false, PointerEventPass.Initial)
            val lane = gestures.lane
            // This observer spans the header too, so a second finger there cancels a drop.
            val gridTop = lane.top - gestures.screenOrigin.y
            val start = down.position + gestures.screenOrigin
            val previous = lastTap
            lastTap = null
            val onGrid = start in gestures.grid
            var gutterTap = onGrid && start.x < lane.left
            var event = currentEvent
            while (event.changes.size == 1) {
                val finger = event.changes.first()
                if ((finger.position - down.position).getDistance() > viewConfiguration.touchSlop) {
                    gutterTap = false
                }
                if (!finger.pressed) {
                    if (gutterTap && finger.uptimeMillis - down.uptimeMillis < viewConfiguration.longPressTimeoutMillis) {
                        if (previous != null &&
                            down.uptimeMillis - previous.uptimeMillis <= viewConfiguration.doubleTapTimeoutMillis &&
                            (down.position - previous.position).getDistance() < viewConfiguration.touchSlop * 4
                        ) {
                            zoom.change(1f, down.position.y - gridTop)
                            finger.consume()
                        } else lastTap = finger
                    }
                    return@awaitEachGesture
                }
                event = awaitPointerEvent(PointerEventPass.Initial)
            }

            gestures.dismiss(keepRange = true)
            val pair = event.changes
            val initial = zoom.factor
            val viewport = lane.height.toInt()
            val midpoint = (pair[0].position.y + pair[1].position.y) / 2f - gridTop
            val anchor = zoom.axis.anchor(zoom.scroll.value, midpoint)
            val span = (pair[0].position - pair[1].position).getDistance()
            var pinching = onGrid && span > 0 && pair.all {
                it.position + gestures.screenOrigin in gestures.grid
            }
            while (true) {
                val fingers = event.changes
                fingers.forEach { it.consume() }
                if (fingers.size != 2 || fingers.any { !it.pressed }) pinching = false
                if (pinching && event.type == PointerEventType.Move) {
                    val a = fingers[0].position
                    val b = fingers[1].position
                    zoom.change(initial * ((a - b).getDistance() / span), (a.y + b.y) / 2f - gridTop, anchor, viewport)
                }
                if (fingers.none { it.pressed }) break
                event = awaitPointerEvent(PointerEventPass.Initial)
            }
        }
    }

private data class PaletteTap(val project: Project, val range: TimeRange?, val releasedAt: Long) {
    fun assignIfCurrent(gestures: TimelineGestures) {
        if (range != null && range == gestures.range && gestures.canManage) gestures.assign(project)
    }
}

internal fun Modifier.timelineGestures(gestures: TimelineGestures, zoom: TimelineZoom) =
    onGloballyPositioned { gestures.origin = it.positionInRoot() }
    .pointerInput(gestures) {
        awaitEachGesture {
            awaitFirstDown(false, PointerEventPass.Initial)
            gestures.touching = true
            try {
                while (awaitPointerEvent(PointerEventPass.Initial).changes.any { it.pressed }) {
                    // Keep navigation disabled until the last pointer leaves the timeline.
                }
            } finally {
                gestures.pressedProject = null
                gestures.touching = false
            }
        }
    }
    .pointerInput(gestures, zoom.scroll) {
        val scope = CoroutineScope(currentCoroutineContext())
        var pendingTap: PaletteTap? = null
        awaitEachGesture {
            // Reuse the next down for normal gesture handling if it isn't a second tap.
            val first = pendingTap
            pendingTap = null
            val down = if (first == null) awaitFirstDown(false, PointerEventPass.Initial)
            else withTimeoutOrNull(viewConfiguration.doubleTapTimeoutMillis) {
                awaitFirstDown(false, PointerEventPass.Initial)
            } ?: run {
                first.assignIfCurrent(gestures)
                return@awaitEachGesture
            }
            val axis = zoom.axis
            val choiceRadius = if (axis.slotPx < 24.dp.toPx()) 24.dp.toPx() else 0f
            val scroll = zoom.scroll
            val start = gestures.origin + down.position
            val lane = gestures.lane
            val project = gestures.projects.entries.firstOrNull { start in it.value }?.key
            val secondTap = first != null && project == first.project && gestures.range == first.range &&
                down.uptimeMillis - first.releasedAt in
                    viewConfiguration.doubleTapMinTimeMillis..viewConfiguration.doubleTapTimeoutMillis
            if (!secondTap) first?.assignIfCurrent(gestures)
            val shared = gestures.selected?.let { entry ->
                gestures.boundaries(entry).firstOrNull { gestures.sharedHandles[it]?.contains(start) == true }
            }
            val handle = gestures.selected?.let {
                gestures.handles.entries.firstOrNull { start in it.value }?.key
            }
            val slot = axis.slotAt(start.y - lane.top, scroll.value)
            if (shared != null) {
                val pairs = gestures.neighbours(gestures.selected!!).filter { it.at == shared.at }
                if (pairs.size > 1 && gestures.chosenBoundary !in pairs) {
                    gestures.boundaryOptions = pairs
                    return@awaitEachGesture
                }
            }
            val options = if (start in lane && slot != null)
                gestures.hits(slot, axis, start.y - lane.top + scroll.value, choiceRadius,
                    start.x - lane.left, (lane.width - 8.dp.toPx()).toInt(), 10.dp.roundToPx(), 48.dp.toPx())
            else emptyList()
            // Expanded tap targets must never start a drag from an adjacent empty slot.
            val entry = if (handle != null) gestures.selected else options.mapNotNull { it.entry }.find {
                slot != null && slot in it.start until it.end &&
                    gestures.lanes.getValue(it.id.toString()).hit(start.x - lane.left,
                        start.y - lane.top + scroll.value, (lane.width - 8.dp.toPx()).toInt(),
                        10.dp.roundToPx(), axis.y(it.start), axis.y(it.end), 0f)
            }
            val slop = viewConfiguration.touchSlop
            var change = down
            gestures.message = null
            if (project != null) {
                // Motion along the strip scrolls it, motion towards the grid starts a drop.
                gestures.pressedProject = project
                val palette = gestures.paletteScroll
                var tap = true
                do {
                    change = nextChange(down.id) ?: return@awaitEachGesture
                    val delta = change.position - down.position
                    if (tap && delta.getDistance() > slop) {
                        tap = false
                        // A second stroke that scrolls or drags leaves the first tap valid.
                        if (secondTap) first?.assignIfCurrent(gestures)
                    }
                    if (!change.pressed) {
                        if (!tap) return@awaitEachGesture
                        when {
                            !gestures.canManage -> gestures.assign(project)
                            change.uptimeMillis - down.uptimeMillis >= viewConfiguration.longPressTimeoutMillis ->
                                if (secondTap) first?.assignIfCurrent(gestures)
                            secondTap -> gestures.editProject(project)
                            else -> pendingTap = PaletteTap(project, gestures.range, change.uptimeMillis)
                        }
                        return@awaitEachGesture
                    }
                    val towards = -delta.x
                    val along = abs(delta.y)
                    // A fast diagonal drop can reach the grid before the first move event.
                    if (towards > slop && (palette.maxValue == 0 || towards >= along ||
                            gestures.origin + change.position in lane)) break
                    if (palette.maxValue > 0 && along > slop) {
                        gestures.pressedProject = null
                        return@awaitEachGesture
                    }
                } while (true)
                gestures.dismiss()
            } else if (handle == null && shared == null) {
                if (entry == null) {
                    if (start !in lane || slot == null) {
                        gestures.dismiss(keepRange = true)
                        return@awaitEachGesture
                    }
                    while (true) {
                        val next = nextChange(down.id) ?: return@awaitEachGesture
                        if ((next.position - down.position).getDistance() > slop) return@awaitEachGesture
                        if (!next.pressed) {
                            gestures.tap(slot, options)
                            next.consume()
                            return@awaitEachGesture
                        }
                    }
                }
                // Until the timeout or a tap, leave movement to verticalScroll.
                val finished = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                    while (true) {
                        val next = nextChange(down.id) ?: break
                        if ((next.position - down.position).getDistance() > slop) break
                        if (!next.pressed) {
                            gestures.tap(entry.start, options)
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
            val initialScroll = scroll.value
            val edge = 40.dp.toPx()
            val speed = 300.dp.toPx()
            var point = start
            var velocity = 0f
            var scrolling: kotlinx.coroutines.Job? = null

            fun updatePreview() {
                val dy = point.y - start.y + (scroll.value - initialScroll)
                if (shared != null) {
                    val move = shared.copy(at = axis.snap(shared.at, dy))
                    gestures.handover = move.takeIf { point in lane }
                    gestures.message = gestures.handover?.let(gestures.day::problem)
                } else {
                    gestures.show(when {
                        point !in lane -> null
                        newEntry != null -> axis.slotAt(point.y - lane.top, scroll.value)?.let {
                            newEntry.copy(start = it, end = it + GridHours.interval)
                        }
                        else -> entry?.drag(handle ?: DragPart.Move, axis, dy)
                    })
                }
            }

            try {
                while (true) {
                    change.consume()
                    if ((change.position - down.position).getDistance() > slop) dragging = true
                    if (dragging) {
                        point = gestures.origin + change.position
                        updatePreview()
                        velocity = when {
                            newEntry != null || point !in lane -> 0f
                            point.y < lane.top + edge -> -speed * (1 - (point.y - lane.top) / edge)
                            point.y > lane.bottom - edge -> speed * (1 - (lane.bottom - point.y) / edge)
                            else -> 0f
                        }
                        if (velocity == 0f) {
                            scrolling?.cancel()
                            scrolling = null
                        } else if (scrolling?.isActive != true && change.pressed) {
                            // The pointer owns scrolling during this drag, even between motion events.
                            scrolling = scope.launch {
                                var last = withFrameNanos { it }
                                while (true) {
                                    val now = withFrameNanos { it }
                                    val seconds = (now - last).coerceAtMost(50_000_000L) / 1e9f
                                    last = now
                                    if (scroll.dispatchRawDelta(velocity * seconds) == 0f) break
                                    updatePreview()
                                }
                            }
                        }
                    }
                    if (!change.pressed) {
                        gestures.release(resizing = handle != null)
                        break
                    }
                    change = nextChange(down.id) ?: break
                }
            } finally {
                scrolling?.cancel()
                gestures.moving = false
                gestures.preview = null
                gestures.handover = null
            }
        }
    }
