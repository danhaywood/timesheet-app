package timesheet.shared

/** Revisions and derived reporting status do not establish edit precedence. */
data class BookingValues(
    val id: String, val origin: String, val project: String, val interval: BookingInterval,
    val notes: String?, val ticketNumbers: List<String>
)
data class BookingInterval(val start: Int?, val seconds: Long)
enum class BookingUnit { EXISTENCE, INTERVAL, PROJECT, NOTES, MEMBERSHIP }
data class BookingDecision(
    val value: BookingValues?, val overridden: Set<BookingUnit> = emptySet(),
    val review: Boolean = false
)

object ActivityComparison {
    fun compare(
        base: BookingValues?, local: BookingValues?, server: BookingValues?,
        confirmedDeletion: Boolean, localCreation: Boolean,
        compatible: (BookingValues) -> Boolean
    ): BookingDecision {
        val held = BookingDecision(local, review = true)
        val rows = listOfNotNull(base, local, server)
        if (rows.map { it.id to it.origin }.distinct().size > 1) return held
        if (base == null) {
            if (local != null && (!localCreation || server != null || confirmedDeletion)) return held
            val candidate = local ?: server
            return if (candidate != null && !compatible(candidate)) held else BookingDecision(candidate)
        }
        if (server == null && !confirmedDeletion) return held
        val displaced = mutableSetOf<BookingUnit>()
        fun <T> choose(unit: BookingUnit, b: T, l: T, s: T): T {
            if (s == b) return l
            if (l != b && l != s) displaced += unit
            return s
        }
        val result = if (server == null || local == null)
            choose(BookingUnit.EXISTENCE, base, local, server)
        else server.copy(
            interval = choose(BookingUnit.INTERVAL, base.interval, local.interval, server.interval),
            project = choose(BookingUnit.PROJECT, base.project, local.project, server.project),
            notes = choose(BookingUnit.NOTES, base.notes, local.notes, server.notes),
            ticketNumbers = choose(BookingUnit.MEMBERSHIP, base.ticketNumbers, local.ticketNumbers, server.ticketNumbers)
        )
        return if (result != null && !compatible(result)) held else BookingDecision(result, displaced)
    }

    /** Resolve a boundary or transfer together, preserving unrelated units on both rows. */
    fun paired(unit: BookingUnit, decisions: List<BookingDecision>, server: List<BookingValues?>,
               compatible: (BookingValues) -> Boolean): List<BookingDecision> {
        require(unit == BookingUnit.INTERVAL || unit == BookingUnit.MEMBERSHIP)
        require(decisions.size == 2 && server.size == 2)
        if (decisions.any { it.review }) return decisions.map { it.copy(review = true) }
        if (decisions.none { unit in it.overridden || BookingUnit.EXISTENCE in it.overridden }) return decisions
        val next = decisions.zip(server).map { (d, s) ->
            val v = d.value
            val merged = when {
                v == null || s == null -> s
                unit == BookingUnit.INTERVAL -> v.copy(interval = s.interval)
                else -> v.copy(ticketNumbers = s.ticketNumbers)
            }
            d.copy(value = merged, overridden = d.overridden + unit)
        }
        return if (next.any { it.value != null && !compatible(it.value) })
            decisions.map { it.copy(review = true) } else next
    }
}
