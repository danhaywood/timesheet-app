package com.danhaywood.timesheetapp

import kotlin.math.roundToInt

/** Round shared boundaries once, so neighbouring entries meet even at fractional densities. */
internal class TimeAxis(val slotPx: Float, val insetPx: Int) {
    fun y(minute: Int) = insetPx +
        ((minute - SampleDay.start) * slotPx / SampleDay.interval).roundToInt()

    val height = y(SampleDay.end) + insetPx

    fun rescale(offset: Int, previous: TimeAxis, viewport: Int): Int {
        val limit = (height - viewport).coerceAtLeast(0)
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
