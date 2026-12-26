package timesheet

import timesheet.shared.EntryBase

data class Lane(val index: Int, val count: Int)
data class Span(val from: Int, val until: Int) {
    override fun toString() = "${wallTime(from)}–${wallTime(until)}"
}

class DayLayout(entries: List<EntryBase>, origins: Map<String, String>) {
    private val positions = mutableMapOf<String, Lane>()
    private val clashes = mutableMapOf<String, MutableList<Span>>()
    val booked = entries.sumOf { it.seconds }
    val distinct: Long
    val excess: Long
    val width get() = positions.values.maxOfOrNull { it.count } ?: 1
    fun lane(id: String) = positions.getValue(id)
    fun warnings(id: String): List<Span> = clashes[id].orEmpty()

    init {
        val timed = entries.filter { it.start != null }.sortedWith(compareBy({ it.start }, { it.id }))
        val group = mutableListOf<EntryBase>()
        var end = 0
        var covered = 0L
        for (row in timed) {
            val start = row.start!!
            if (start >= end && group.isNotEmpty()) {
                place(group, origins)
                group.clear()
            }
            group.add(row)
            covered += maxOf(0, row.end!! - maxOf(start, end))
            end = maxOf(end, row.end!!)
        }
        if (group.isNotEmpty()) place(group, origins)
        distinct = covered
        excess = timed.sumOf { it.seconds } - covered

        // Each span between consecutive endpoints has a constant set of participants.
        val starts = timed.groupBy { it.start!! }
        val ends = timed.groupBy { it.end!! }
        val active = mutableSetOf<String>()
        var previous = 0
        for (at in (starts.keys + ends.keys).sorted()) {
            if (active.size > 1) for (id in active) {
                val spans = clashes.getOrPut(id) { mutableListOf() }
                val from = if (spans.lastOrNull()?.until == previous) spans.removeLast().from else previous
                spans.add(Span(from, at))
            }
            ends[at]?.forEach { active.remove(it.id) }
            starts[at]?.forEach { active.add(it.id) }
            previous = at
        }
    }

    private fun place(group: List<EntryBase>, origins: Map<String, String>) {
        val lanes = mutableMapOf<String, Int>()
        val primary = mutableListOf<EntryBase>()
        for (row in group.sortedBy { origins[it.id] != "ANDROID" }) {
            if (primary.none { it.start!! < row.end!! && row.start!! < it.end!! }) {
                primary.add(row)
                lanes[row.id] = 0
            }
        }
        val ends = mutableListOf<Int>()
        for (row in group) {
            if (row.id in lanes) continue
            val free = ends.indexOfFirst { it <= row.start!! }
            val index = if (free < 0) ends.size else free
            if (free < 0) ends.add(row.end!!) else ends[index] = row.end!!
            lanes[row.id] = index + 1
        }
        lanes.forEach { (id, lane) -> positions[id] = Lane(lane, ends.size + 1) }
    }
}

// A new pair starts with zero overlap, even if another pair improves.
internal fun checkClashes(entries: List<EntryBase>, edited: EntryBase?, from: Int, until: Int) {
    for (other in entries) {
        val start = other.start ?: continue
        if (other.id == edited?.id) continue
        val end = other.end!!
        val before = edited?.start?.let { minOf(end, edited.end!!) - maxOf(start, it) } ?: 0
        val overlap = Span(maxOf(start, from), minOf(end, until))
        require(overlap.until - overlap.from <= maxOf(0, before)) {
            "Draft ${Span(from, until)} increases overlap with ${other.project} ${Span(start, end)} " +
                "(${other.id}) at $overlap. Reduce the overlap or choose another time."
        }
    }
}
