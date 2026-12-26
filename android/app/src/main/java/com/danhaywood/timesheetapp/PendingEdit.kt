package com.danhaywood.timesheetapp

// An absent key represents a missing record. Values are canonical local snapshots.
internal data class PendingEdit(
    val before: Map<String, String>,
    val after: Map<String, String>
) {
    val targets = (before.keys + after.keys).filterTo(mutableSetOf()) { before[it] != after[it] }

    fun changedOnly() = PendingEdit(before.filterKeys { it in targets }, after.filterKeys { it in targets })

    // A day Undo can leave a new ticket in the catalogue.
    fun combine(next: PendingEdit, dispatched: Boolean): PendingEdit? {
        if (dispatched || !targets.containsAll(next.targets)) return null
        if ((targets - next.targets).any { !it.startsWith("ticket/") }) return null
        // Removing a ticket and creating a new one under its number changes identity.
        if (next.targets.any { it.startsWith("ticket/") && it !in after && it in next.after }) return null
        if (next.targets.any { after[it] != next.before[it] }) return null
        return PendingEdit(before, (after - next.targets) + next.after).changedOnly()
    }
}
