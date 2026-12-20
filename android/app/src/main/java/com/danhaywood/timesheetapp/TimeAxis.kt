package com.danhaywood.timesheetapp

import kotlin.math.roundToInt

/** Round shared boundaries once, so neighbouring entries meet even at fractional densities. */
internal class TimeAxis(val slotPx: Float, val insetPx: Int) {
    fun y(minute: Int) = insetPx +
        ((minute - SampleDay.start) * slotPx / SampleDay.interval).roundToInt()

    val initialScroll = y(SampleDay.coreStart) - insetPx
    val height = y(SampleDay.end) + insetPx

    fun slotAt(viewY: Float, scroll: Int): Int? {
        val pixel = viewY + scroll
        if (pixel < y(SampleDay.start) || pixel >= y(SampleDay.end)) return null
        return (SampleDay.start until SampleDay.end step SampleDay.interval).last { y(it) <= pixel }
    }

    fun snap(minute: Int, displacement: Float): Int {
        val pixel = y(minute) + displacement
        val estimate = ((pixel - insetPx) / slotPx).roundToInt()
        // Include out-of-day candidates so validation can explain the limit.
        return (estimate + 1 downTo estimate - 1)
            .map { SampleDay.start + it * SampleDay.interval }
            .minBy { kotlin.math.abs(y(it) - pixel) }
    }

    fun rescale(offset: Int, previous: TimeAxis, viewport: Int): Int {
        val limit = (height - viewport).coerceAtLeast(0)
        if (offset == previous.initialScroll) return initialScroll.coerceAtMost(limit)
        if (offset <= previous.insetPx) return offset.coerceIn(0, limit)

        // Map within the actual rounded slot. Its last pixel must stay before the next boundary.
        val start = (SampleDay.start until SampleDay.end step SampleDay.interval)
            .last { previous.y(it) <= offset }
        val end = start + SampleDay.interval
        val fraction = (offset - previous.y(start)).toFloat() / (previous.y(end) - previous.y(start))
        val target = y(start) + (fraction * (y(end) - y(start))).roundToInt()
        return minOf(target, y(end) - 1, limit)
    }
}

/** Keep the original fractional time throughout a pinch, even across a reversal. */
internal data class TimeAnchor(val minute: Int, val fraction: Float) {
    fun scrollOn(axis: TimeAxis, focusY: Float, viewport: Int): Int {
        val top = axis.y(minute)
        val span = axis.y(minute + SampleDay.interval) - top
        return (top + fraction * span - focusY).roundToInt()
            .coerceIn(0, (axis.height - viewport).coerceAtLeast(0))
    }
}

internal fun TimeAxis.anchor(scroll: Int, focusY: Float): TimeAnchor {
    val minute = slotAt(focusY, scroll) ?: if (scroll + focusY < insetPx) SampleDay.start
        else SampleDay.end - SampleDay.interval
    val top = y(minute)
    return TimeAnchor(minute, (scroll + focusY - top) / (y(minute + SampleDay.interval) - top))
}

internal object Zoom {
    private val stops = listOf(0.5f, 1f, 1.5f, 2f, 3f)
    fun limit(value: Float) = value.coerceIn(stops.first(), stops.last())
    fun larger(value: Float) = stops.firstOrNull { it > value }
    fun smaller(value: Float) = stops.lastOrNull { it < value }
}
