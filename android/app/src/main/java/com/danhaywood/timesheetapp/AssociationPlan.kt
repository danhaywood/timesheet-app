package com.danhaywood.timesheetapp

import timesheet.shared.CatalogueDecision
import timesheet.shared.CatalogueIdentity
import timesheet.shared.compareBaseline

internal data class AssociationPlan(
    val decision: CatalogueDecision,
    val matches: Map<String, String>,
    val exceptions: Map<String, String>,
    val additions: Set<String>
)

internal fun compareCatalogue(
    identity: CatalogueIdentity, binding: Binding, saved: CatalogueIdentity?,
    agreed: Map<String, CatalogueVersion>, incoming: Map<String, CatalogueVersion>,
    protected: Set<String>, known: Map<String, String>, live: Map<String, String>,
    removed: List<RemovedGeneration>, unresolved: Map<String, String>,
    history: List<RemovedGeneration> = emptyList()
): AssociationPlan {
    val issues = unresolved.toMutableMap()
    val first = saved == null
    val deleted = removed.mapTo(mutableSetOf()) { it.record }
    var unsafe = removed.take(history.size) != history ||
        first && (known.isNotEmpty() || unresolved.isNotEmpty() || history.isNotEmpty())
    for ((key, base) in agreed) {
        val next = incoming[key]
        val issue = when {
            next == null -> if (key in deleted) "Deletion requires review" else "Missing from download"
            !first && known[key] != live[key] -> "Generation changed or unknown"
            first && key in deleted -> "Key has deletion history"
            next.revision < base.revision || next.revision == base.revision && next.fields != base.fields ||
                next.fields["clientCode"] != base.fields["clientCode"] -> {
                if (!first) unsafe = true
                "Check revision or ownership"
            }
            first && key in protected -> "Local change without verified generation"
            first && base != next -> "Changed since last agreement"
            else -> null
        }
        if (issue != null) issues[key] = issue
    }
    for (key in incoming.keys - agreed.keys) {
        if (key in protected) issues[key] = "Local key in use"
    }
    for ((key, value) in incoming) {
        val parent = value.fields["clientCode"] ?: continue
        if ("client/$parent" in issues) issues[key] = "Client requires review"
    }
    val decision = identity.compareBaseline(saved?.origin ?: binding.origin, saved?.ownerId ?: binding.ownerId,
        saved?.datasetId, saved?.restoreId, unsafe)
    return AssociationPlan(decision, live.filterKeys { it in agreed && it !in issues }, issues,
        incoming.keys - agreed.keys - issues.keys)
}
