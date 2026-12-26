package com.danhaywood.timesheetapp

import java.util.UUID
import kotlinx.serialization.json.*
import timesheet.shared.CatalogueCommand
import timesheet.shared.CatalogueIdentity
import timesheet.shared.CatalogueParent

internal data class SyncDecision(
    val value: CatalogueFields?,
    val displaced: Set<String> = emptySet(),
    val hold: String? = null
)

// Presence is a separate decision from field equality. A missing download is not a tombstone.
internal fun reconcile(
    base: CatalogueFields?, phone: CatalogueFields?, web: CatalogueFields?,
    known: String?, live: String?, removed: List<RemovedGeneration>,
    created: Boolean, deleted: Boolean, inUse: Boolean
): SyncDecision {
    fun hold(reason: String) = SyncDecision(phone, hold = reason)
    if (base == null) return when {
        phone != null && (web != null || !created) -> hold("Local identity unresolved")
        phone != null && removed.isNotEmpty() -> hold("Key has deletion history")
        else -> SyncDecision(phone ?: web)
    }
    if (known == null) return hold(if (web == null) "Missing from download" else "Unknown generation")
    if (phone == null && !deleted) return hold("Local deletion unverified")
    if (web == null) {
        if (removed.none { it.generation == known && it.client == base["clientCode"] })
            return hold("Missing from download")
        if (inUse) return hold("Deletion would break a link")
        return SyncDecision(null, if (phone != null && phone != base) setOf("record") else emptySet())
    }
    if (known != live) return hold("Generation changed")
    if (web["clientCode"] != base["clientCode"] || phone != null && phone["clientCode"] != base["clientCode"])
        return hold("Ownership changed")
    if (phone == null) return when {
        web != base -> SyncDecision(web, setOf("record"))
        inUse -> hold("Record still in use")
        else -> SyncDecision(null)
    }
    val displaced = mutableSetOf<String>()
    val result = web.mapValues { (field, remote) ->
        val local = phone[field]
        val old = base[field]
        if (remote == old) local else {
            if (local != old && local != remote) displaced += field
            remote
        }
    }
    return SyncDecision(result, displaced)
}

internal fun deliveryOrder(key: String, delete: Boolean): Int = when {
    key.startsWith("client/") -> if (delete) 3 else 0
    else -> if (delete) 2 else 1
}

internal fun catalogueCommand(
    identity: CatalogueIdentity, record: String, value: CatalogueFields?, generation: String?,
    revision: Long?, parent: CatalogueParent?
): CatalogueCommand {
    val kind = record.substringBefore('/').uppercase()
    val action = when {
        value == null -> "DELETE"
        revision == null -> "CREATE"
        else -> "UPDATE"
    }
    val wire = value?.let { f ->
        buildJsonObject {
            fun text(name: String, source: String = name) = put(name, f[source] as String?)
            when (kind) {
                "CLIENT" -> {
                    text("name")
                    put("included", f["included"] as Boolean)
                    text("ticketPrefix")
                    put("ticketPolicy", f["ticketPolicy"] as String? ?: "OPTIONAL")
                }
                "PROJECT" -> {
                    text("name")
                    text("description")
                    put("active", f["active"] as Boolean)
                    put("palettePosition", f["position"] as Int)
                    put("colour", "#%06X".format((f["argb"] as Int) and 0xffffff))
                    putJsonArray("aliases") { (f["aliases"] as List<*>).forEach { add(it as String) } }
                }
                "TICKET" -> {
                    text("summary", "title")
                    text("description")
                }
            }
        }
    }
    return CatalogueCommand(identity.datasetId, identity.restoreId, identity.ownerId,
        UUID.randomUUID().toString(), kind, action, record.substringAfter('/'), generation, revision, parent, wire)
}
