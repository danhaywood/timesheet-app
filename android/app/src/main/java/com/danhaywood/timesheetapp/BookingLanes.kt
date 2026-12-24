package com.danhaywood.timesheetapp

// Both Android sources retain exact local minutes, including the exclusive end at 1440.
internal data class Booking(val id: String, val start: Int, val end: Int, val origin: ActivityOrigin) {
    fun intersection(other: Booking) = (minOf(end, other.end) - maxOf(start, other.start)).coerceAtLeast(0)
}

internal fun Allocation.booking() = Booking(id.toString(), start, end, origin)
internal fun AllocationRow.booking() = if (unscheduledSeconds == null) Booking(id, start, end, origin) else null

internal data class BookingLane(val index: Int, val count: Int) {
    val overlaps get() = count > 1

    fun hit(x: Float, y: Float, width: Int, strip: Int?, top: Int, bottom: Int, touch: Float): Boolean {
        val left = edge(index, width, strip)
        val right = edge(index + 1, width, strip)
        // Shift edge targets inward so the palette never steals their touch area.
        val target = maxOf((right - left).toFloat(), touch)
        val x0 = ((left + right - target) / 2).coerceIn(0f, (width - target).coerceAtLeast(0f))
        val x1 = if (strip != null && index == 0) maxOf(x0 + target, right + touch / 2)
            else x0 + target
        val dy = (touch - (bottom - top)).coerceAtLeast(0f) / 2
        return x >= x0 && x < x1 && y >= top - dy && y < bottom + dy
    }

    // Pass a narrow strip width for Local, or omit it for equal Server columns.
    fun edge(boundary: Int, width: Int, strip: Int? = null): Int = when {
        boundary == 0 -> 0
        strip == null -> width * boundary / count
        else -> width - minOf(strip * (count - 1), width / 2) * (count - boundary) / (count - 1).coerceAtLeast(1)
    }
}

internal fun bookingLanes(day: List<Booking>): Map<String, BookingLane> = buildMap {
    val sorted = day.sortedWith(compareBy(Booking::start, Booking::id))
    var from = 0
    while (from < sorted.size) {
        var until = from + 1
        var end = sorted[from].end
        while (until < sorted.size && sorted[until].start < end) {
            end = maxOf(end, sorted[until++].end)
        }
        val group = sorted.subList(from, until)
        val main = mutableListOf<Booking>()
        // A later Android capture can take precedence over an earlier web booking.
        for (booking in group.sortedBy { it.origin != ActivityOrigin.ANDROID }) {
            if (main.none { it.intersection(booking) > 0 }) main.add(booking)
        }
        val ends = mutableListOf<Int>()
        val indices = group.map { item ->
            if (item in main) 0 else {
                val free = ends.indexOfFirst { it <= item.start }
                if (free < 0) {
                    ends.add(item.end)
                    ends.size
                } else {
                    ends[free] = item.end
                    free + 1
                }
            }
        }
        group.forEachIndexed { i, item -> put(item.id, BookingLane(indices[i], ends.size + 1)) }
        from = until
    }
}
