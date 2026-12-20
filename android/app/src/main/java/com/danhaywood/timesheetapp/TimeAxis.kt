package com.danhaywood.timesheetapp

import kotlin.math.roundToInt

/** Round shared boundaries once, so neighbouring entries meet even at fractional densities. */
internal class TimeAxis(val slotPx: Float, val insetPx: Int) {
    fun y(minute: Int) = insetPx +
        ((minute - GridHours.start) * slotPx / GridHours.interval).roundToInt()

    val initialScroll = y(GridHours.coreStart) - insetPx
    val height = y(GridHours.end) + insetPx

    fun slotAt(viewY: Float, scroll: Int): Int? {
        val pixel = viewY + scroll
        if (pixel < y(GridHours.start) || pixel >= y(GridHours.end)) return null
        return (GridHours.start until GridHours.end step GridHours.interval).last { y(it) <= pixel }
    }

    fun snap(minute: Int, displacement: Float): Int {
        val pixel = y(minute) + displacement
        val estimate = ((pixel - insetPx) / slotPx).roundToInt()
        // Include out-of-day candidates so validation can explain the limit.
        return (estimate + 1 downTo estimate - 1)
            .map { GridHours.start + it * GridHours.interval }
            .minBy { kotlin.math.abs(y(it) - pixel) }
    }
}

/** Keep the original fractional time throughout a pinch, even across a reversal. */
internal data class TimeAnchor(val minute: Int, val fraction: Float) {
    fun scrollOn(axis: TimeAxis, focusY: Float, viewport: Int): Int {
        val top = axis.y(minute)
        val span = axis.y(minute + GridHours.interval) - top
        return (top + fraction * span - focusY).roundToInt()
            .coerceIn(0, (axis.height - viewport).coerceAtLeast(0))
    }
}

internal fun TimeAxis.anchor(scroll: Int, focusY: Float): TimeAnchor {
    val minute = slotAt(focusY, scroll) ?: if (scroll + focusY < insetPx) GridHours.start
        else GridHours.end - GridHours.interval
    val top = y(minute)
    return TimeAnchor(minute, (scroll + focusY - top) / (y(minute + GridHours.interval) - top))
}

internal object Zoom {
    private val stops = listOf(0.25f, 0.5f, 0.75f, 1f, 1.25f, 1.5f)
    val range = stops.first()..stops.last()
    fun limit(value: Float) = value.coerceIn(range)
    fun larger(value: Float) = stops.firstOrNull { it > value }
    fun smaller(value: Float) = stops.lastOrNull { it < value }
}
