package com.danhaywood.timesheetapp

// Values use business keys even for relationships represented locally by UUIDs.
internal typealias CatalogueFields = Map<String, Any?>
internal data class CatalogueVersion(val revision: Long, val fields: CatalogueFields)

internal data class CataloguePlan(
    val additions: Set<String>,
    val updates: Set<String>,
    val preserved: Set<String>,
    val deferred: Map<String, String>
) {
    fun accepts(key: String) = key in additions || key in updates
}

internal fun planCatalogue(
    agreed: Map<String, CatalogueVersion>,
    working: Map<String, CatalogueFields>,
    incoming: Map<String, CatalogueVersion>,
    protected: Set<String>
): CataloguePlan {
    val additions = mutableSetOf<String>()
    val updates = mutableSetOf<String>()
    val deferred = linkedMapOf<String, String>()
    val preserved = protected.toMutableSet()
    for (key in agreed.keys + working.keys) {
        if (working[key] != agreed[key]?.fields) preserved += key
    }
    for (key in agreed.keys - incoming.keys) deferred[key] = "Missing from download"

    for ((key, next) in incoming) {
        val base = agreed[key]
        val parent = next.fields["clientCode"]?.let { "client/$it" }
        if (base != null) {
            require(next.revision >= base.revision)
            require(next.revision != base.revision || next == base)
            require(next.fields["clientCode"] == base.fields["clientCode"])
        }
        if (parent != null) require(parent in incoming)
        if (next == base) continue
        when {
            key in preserved -> deferred[key] = "Local change preserved"
            parent != null && parent in preserved && (parent !in agreed || parent !in working) ->
                deferred[key] = "Client identity unresolved"
            base == null -> additions += key
            else -> updates += key
        }
    }
    return CataloguePlan(additions, updates, preserved, deferred)
}
