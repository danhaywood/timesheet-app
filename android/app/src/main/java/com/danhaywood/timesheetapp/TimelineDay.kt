package com.danhaywood.timesheetapp

import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

internal enum class EditKind { Change, Undo, Redo }

internal enum class DragPart { Move, Start, End }

internal fun Allocation.drag(part: DragPart, axis: TimeAxis, dy: Float): Allocation {
    val nextStart = axis.snap(start, dy)
    return when (part) {
        DragPart.Start -> copy(start = nextStart)
        DragPart.End -> copy(end = axis.snap(end, dy))
        DragPart.Move -> copy(start = nextStart, end = nextStart + (end - start))
    }
}

internal data class TimeRange(val start: Int, val end: Int) {
    val label get() = "${time(start)}–${time(end)}"

    companion object {
        fun slots(first: Int, last: Int) =
            TimeRange(minOf(first, last), maxOf(first, last) + GridHours.interval)
    }
}

internal data class Handover(val before: Allocation, val after: Allocation, val at: Int) {
    val left get() = before.copy(end = at)
    val right get() = after.copy(start = at)
}

internal class TimelineDay(
    initial: List<Allocation> = SampleDay.entries,
    val projects: List<Project> = Project.entries,
    private val submit: ((TimelineDay, List<Allocation>, EditKind, List<Ticket>) -> Boolean)? = null,
    initialBook: TicketBook = TicketBook(),
    val context: DayContext = DayContext(),
    private val favourites: FavouriteState? = null
) {
    var book by mutableStateOf(initialBook)
        private set
    var editor by mutableStateOf<AllocationDraft?>(null)
    var deleted by mutableStateOf(false)
    private val active = projects.filter { it.active }
    val activeProjects by androidx.compose.runtime.derivedStateOf {
        if (favourites == null) active else active.displayOrder(favourites.ids)
    }
    fun isFavourite(project: Project) = favourites?.ids?.contains(project.id) == true
    var entries by mutableStateOf(initial)
        private set
    private val history = mutableStateListOf<List<Allocation>>()
    private val future = mutableStateListOf<List<Allocation>>()
    val canRedo get() = future.isNotEmpty()
    val canUndo get() = history.isNotEmpty()

    // The isolated sample retains its familiar mixed-case labels.
    fun label(project: Project) = if (submit == null) project.name else project.code

    fun protectedTickets(): Set<java.util.UUID> = buildSet {
        fun include(items: List<Allocation>) {
            for (entry in items) entry.links.mapTo(this) { it.ticketId }
        }
        history.forEach(::include)
        future.forEach(::include)
        editor?.let { addAll(it.protectedTickets()) }
    }

    fun deletionProblem(ticket: Ticket): String? = when {
        context.hidden.any { ticket.number in it.ticketNumbers.readNumbers() } ||
            ticket.id in book.otherUses || entries.any { entry -> entry.links.any { it.ticketId == ticket.id } } ->
            "An activity uses this ticket."
        ticket.id in protectedTickets() -> "A draft, Undo or Redo still needs this ticket."
        else -> null
    }

    // A catalogue refresh changes display values even when no allocation has changed.
    fun refreshed(snapshot: DaySnapshot): TimelineDay? {
        val byId = snapshot.projects.associateBy { it.id }
        fun rebind(items: List<Allocation>) = items.map {
            it.copy(project = byId.getValue(it.project.id))
        }
        // New catalogue revisions rebind history to the same projects and tickets.
        // Keep the stricter context check for hidden work, days and activities.
        fun DayContext.workReferences() = references.filterKeys { !it.catalogueKey() }
        if (snapshot.context.hidden != context.hidden ||
            snapshot.context.workReferences() != context.workReferences() ||
            rebind(entries) != snapshot.entries) return null
        return TimelineDay(snapshot.entries, snapshot.projects, submit, snapshot.book, snapshot.context, favourites).also {
            if ((history + future).any { step -> step.any { row -> row.project.id !in byId } }) return@also
            val past = history.map(::rebind)
            val upcoming = future.map(::rebind)
            if ((past + upcoming).all { step -> step.all(snapshot.book::accepts) }) {
                it.history.addAll(past)
                it.future.addAll(upcoming)
            }
            it.editor = editor?.rebind(snapshot.projects, snapshot.entries, book, snapshot.book)
        }
    }

    fun undo() {
        commit(history.lastOrNull() ?: return, EditKind.Undo)
    }

    fun redo() {
        commit(future.lastOrNull() ?: return, EditKind.Redo)
    }

    fun gap(slot: Int): TimeRange? {
        val start = (entries.map { it.end } + context.hidden.filter { it.unscheduledSeconds == null }.map { it.end })
            .filter { it in GridHours.start..slot }.maxOrNull() ?: return null
        val end = entries.filter { it.start > slot }.minOfOrNull { it.start } ?: return null
        return TimeRange(start, end).takeIf { problem(it) == null }
    }

    fun problem(range: TimeRange): String? = problem(range, entries, context.firstFree, ::label)

    private fun replacing(vararg changed: Allocation) =
        (entries.filterNot { old -> changed.any { it.id == old.id } } + changed).sortedWith(allocationOrder)

    fun problem(candidate: Allocation) = problem(TimeRange(candidate.start, candidate.end), emptyList())
        ?: clashProblem(entries, replacing(candidate), context, ::label)

    fun problem(move: Handover): String? {
        if (move.before.end != move.after.start || move.before !in entries || move.after !in entries)
            return "Entries no longer meet"
        if (move.at - move.before.start < GridHours.interval || move.after.end - move.at < GridHours.interval)
            return "Minimum 15 minutes"
        return if (move.at % GridHours.interval != 0) "Use quarter-hours"
        else clashProblem(entries, replacing(move.left, move.right), context, ::label)
    }

    fun save(move: Handover): String? {
        problem(move)?.let { return it }
        return commit(replacing(move.left, move.right))
    }

    fun save(candidate: Allocation, changes: List<Ticket> = emptyList()): String? {
        if (candidate.project !in projects || (!candidate.project.active &&
                entries.none { it.id == candidate.id && it.project.id == candidate.project.id })) {
            return "Project unavailable"
        }
        problem(candidate)?.let { return it }
        return commit(replacing(candidate), changes = changes)
    }

    fun delete(entry: Allocation) {
        commit(entries.filterNot { it.id == entry.id })
    }

    private fun commit(next: List<Allocation>, kind: EditKind = EditKind.Change,
        changes: List<Ticket> = emptyList()): String? {
        if (next == entries && changes.isEmpty()) return null
        val updated = book.updated(changes)
        if (!next.all(updated::accepts)) return "Remove tickets belonging to another client"
        validationProblem(next)?.let { return it }
        if (submit == null) publish(next, kind, changes)
        else if (!submit.invoke(this, next, kind, changes)) return "Day unavailable"
        return null
    }

    fun publish(next: List<Allocation>, kind: EditKind, changes: List<Ticket>) {
        book = book.updated(changes)
        editor = null
        if (entries == next) return
        when (kind) {
            EditKind.Change -> {
                history.add(entries)
                future.clear()
            }
            EditKind.Undo -> {
                history.removeAt(history.lastIndex)
                future.add(entries)
            }
            EditKind.Redo -> {
                future.removeAt(future.lastIndex)
                history.add(entries)
            }
        }
        deleted = kind != EditKind.Undo && next.size < entries.size
        entries = next
    }
}

private fun problem(range: TimeRange, others: List<Allocation>, firstFree: Int = GridHours.start,
    label: (Project) -> String = { it.code }): String? {
    val (start, end) = range
    if (start < GridHours.start || end > GridHours.end) return "Outside ${time(GridHours.start)}–${time(GridHours.end)}"
    if (start < firstFree) return "Overlaps earlier work"
    if (end - start < GridHours.interval) return "Minimum 15 minutes"
    if (start % GridHours.interval != 0 || end % GridHours.interval != 0) return "Use quarter-hours"
    val conflict = others.firstOrNull { it.start < end && start < it.end }
    return conflict?.let { "Overlaps ${label(it.project)}" }
}

internal fun validationProblem(next: List<Allocation>): String? {
    if (next.distinctBy { it.id }.size != next.size) return "Duplicate entry"
    next.forEachIndexed { index, entry ->
        val neighbour = next.getOrNull(index - 1)
        if (neighbour != null && neighbour.start > entry.start) return "Unordered entries"
        problem(TimeRange(entry.start, entry.end), emptyList())?.let { return it }
    }
    return null
}

internal val allocationOrder = compareBy<Allocation>({ it.start }, { it.id.toString() })

// Compare each affected pair independently, including protected early work.
internal fun clashProblem(before: List<Allocation>, after: List<Allocation>, context: DayContext,
    label: (Project) -> String = { it.code }): String? {
    val early = context.hidden.mapNotNull { it.booking() }
    val old = (before.map { it.booking() } + early).associateBy { it.id }
    val visible = after.associateBy { it.id.toString() }
    val next = after.map { it.booking() } + early
    for (item in next) {
        val previous = old[item.id]
        if (previous == item) continue
        for (other in next) {
            if (other.id == item.id) continue
            val now = item.intersection(other)
            if (now == 0) continue
            val was = old[other.id]?.let { previous?.intersection(it) } ?: 0
            if (now > was) return "Overlaps " + (visible[other.id]?.let { label(it.project) } ?: "earlier work")
        }
    }
    return null
}
