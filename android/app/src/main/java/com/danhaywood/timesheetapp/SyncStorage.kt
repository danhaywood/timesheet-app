package com.danhaywood.timesheetapp

import androidx.room.withTransaction
import java.util.UUID
import org.json.JSONObject
import timesheet.shared.CatalogueDecision
import timesheet.shared.CatalogueParent

internal class SyncReport {
    var activities: ActivitySync? = null
    val uploads = linkedSetOf<String>()
    val downloads = linkedSetOf<String>()
    val merges = linkedSetOf<String>()
    val corrections = linkedSetOf<String>()
    val held = linkedMapOf<String, String>()
    val changed get() = uploads + downloads + merges + corrections
}

private fun CatalogueFields.payload() = JSONObject(mapValues { it.value ?: JSONObject.NULL }).toString()
private fun CatalogueFields.parent() = this["clientCode"]?.let { "client/$it" }

// Rebuild only the changed rows, translating business keys into stable Room identities.
private suspend fun TimesheetDatabase.writeValue(key: String, value: CatalogueFields?) {
    val code = key.substringAfter('/')
    val clients = projects().clients()
    fun id(old: String?) = old ?: UUID.randomUUID().toString()
    fun parent() = clients.single { it.code == value?.get("clientCode") }.id
    when (key.substringBefore('/')) {
        "client" -> {
            val old = clients.find { it.code == code }
            if (value == null) {
                check(projects().deleteUnused(requireNotNull(old).id) == 1)
                if (!projects().isReserved(code)) projects().reserve(RetiredClient(code))
                return
            }
            val name = value["name"] as String
            val row = ClientRow(id(old?.id), name, name.nameKey(), value["included"] as Boolean,
                value["ticketPrefix"] as String?, value["ticketPolicy"] as String?, code)
            if (old == null) {
                sync().restoreClient(code)
                projects().insert(row)
            } else projects().update(row)
        }
        "project" -> {
            val old = projects().projects().find { it.code == code }
            if (old != null) projects().clearAliases(old.id)
            if (value == null) {
                check(sync().removeProject(requireNotNull(old).id) == 1)
                return
            }
            val name = value["name"] as String
            val row = ProjectRow(id(old?.id), name, value["argb"] as Int, value["position"] as Int,
                value["active"] as Boolean, name.nameKey(), parent(), value["description"] as String?, code)
            if (old == null) projects().insert(row) else projects().update(row)
            (value["aliases"] as List<*>).forEachIndexed { index, a ->
                val alias = a as String
                projects().insert(AliasRow(row.id, alias.nameKey(), alias, index))
            }
        }
        "ticket" -> {
            val old = tickets().all().find { it.number.ticketKey() == code }
            if (value == null) {
                check(old != null && tickets().deleteUnused(old.id, old.clientId) == 1)
                return
            }
            val title = value["title"] as String?
            val description = value["description"] as String?
            val row = TicketRow(id(old?.id), parent(), code, code.lowercase(), title.orEmpty(),
                description.orEmpty(), title == null, description == null)
            if (old == null) tickets().insert(row) else tickets().update(row)
        }
    }
}

private suspend fun TimesheetDatabase.referencedKeys(queued: List<PendingRow>): Set<String> {
    val used = sync().usedProjects().toSet()
    val keys = projects().projects().filter { it.id in used }.mapTo(mutableSetOf()) { "project/" + it.code }
    for (row in tickets().otherUses("")) row.ticketNumbers.readNumbers().mapTo(keys) { "ticket/$it" }
    for (row in queued) {
        val edit = row.edit()
        for (side in listOf(edit.before, edit.after)) for ((key, text) in side) {
            if (!key.startsWith("entry/")) continue
            val entry = JSONObject(text)
            keys += "project/" + entry.optString("projectCode")
            val tickets = entry.optJSONArray("ticketNumbers") ?: continue
            for (i in 0 until tickets.length()) keys += "ticket/" + tickets.getString(i)
        }
    }
    return keys
}

private fun <T> Map<String, T>.inDependencyOrder(deleting: (String) -> Boolean) =
    keys.sortedWith(compareBy({ deliveryOrder(it, deleting(it)) }, { it }))

// One transaction plans against the latest rows, commits all safe inbound changes and
// freezes at most one outgoing command. Recompute dependencies after every receipt.
internal suspend fun TimesheetDatabase.reconcilePass(
    download: CatalogueDownload, report: SyncReport, skip: Map<String,String>, allowSend: Boolean
): Attempt? = withTransaction {
    val state = compare(download)
    check(state.plan.decision == CatalogueDecision.READY)
    val base = state.baseline.associateBy { it.record }
    val local = state.working.mapValues { fields(it.value) }
    val payloads = download.snapshot.agreedValues()
    val web = payloads.mapValues { fields(it.value) }
    val refs = download.snapshot.references.associateBy { it.record }
    val known = association().evidence().associate { it.record to it.generation }
    val done = sync().resolved().mapTo(mutableSetOf()) { it.logical to it.record }
    val pending = state.queued.flatMap { row ->
        row.edit().targets.filter { it.catalogueKey() && (row.operation to it) !in done }.map { it to row }
    }.groupBy({ it.first }, { it.second })
    val held = report.held
    held.clear()
    held.putAll(skip)
    for (attempt in sync().uncertain()) held[attempt.record] = "Awaiting verified reply"
    val used = referencedKeys(state.queued)
    val waitingForChildren = mutableSetOf<String>()
    val uploadOnly = mutableSetOf<String>()
    val decisions = linkedMapOf<String, SyncDecision>()
    val keys = base.keys + local.keys + web.keys + pending.keys
    for (key in keys.sorted()) {
        val edits = pending[key].orEmpty()
        val old = base[key]?.let { fields(it.payload) }
        val phone = local[key]
        val remote = web[key]
        val created = edits.firstOrNull()?.edit()?.let { key !in it.before && key in it.after } == true
        val deleted = edits.lastOrNull()?.edit()?.let { key in it.before && key !in it.after } == true
        val isParent = key.startsWith("client/")
        val hasChildren = isParent && (local.values + web.values).any { it.parent() == key }
        val outcome = reconcile(old, phone, remote, known[key], download.generations[key],
            download.deletions.filter { it.record == key }, created || isParent && old == null &&
                phone != null && pending.keys.any { local[it]?.parent() == key && it !in base },
            deleted, key in used || hasChildren)
        val reason = when {
            key in held -> held[key]
            edits.any { it.delivery == Delivery.Sent || it.delivery == Delivery.Conflict } -> "Legacy delivery requires review"
            old == null && key.startsWith("client/") && key.substringAfter('/') in state.reserved -> "Reserved client code"
            old != null && phone != null && edits.any { key !in it.edit().after } -> "Local key reused"
            else -> outcome.hold
        }
        if (reason != null) {
            if (isParent && hasChildren && deleted && reason == "Record still in use" && key !in held)
                waitingForChildren += key
            held[key] = reason
        } else {
            val v = outcome.value
            decisions[key] = if (isParent && v != null && v["ticketPolicy"] == null)
                outcome.copy(value = v + ("ticketPolicy" to (old?.get("ticketPolicy") ?: "OPTIONAL")))
            else outcome
        }
    }

    // Resolve name collisions before freeing any participating name, allowing swaps.
    val clients = projects().clients()
    val owners = clients.associate { it.nameKey to "client/" + it.code }
    val names = decisions.filterKeys { it.startsWith("client/") }.mapValues {
        (it.value.value?.get("name") as String?)?.nameKey()
    }
    do {
        val size = held.size
        for ((key,name) in names) {
            if (name == null || key in held) continue
            val holder = owners[name]
            if (names.count { it.value == name } > 1 && holder != key ||
                holder != null && holder != key && (holder in held || names[holder] == null))
                held[key] = "Client name already in use"
        }
    } while (held.size > size)
    for (client in clients) {
        val key = "client/" + client.code
        if (key !in held && names[key] != null && names[key] != client.nameKey)
            projects().update(client.copy(nameKey = UUID.randomUUID().toString()))
    }

    val send = linkedMapOf<String, CatalogueFields?>()
    for (key in decisions.inDependencyOrder { decisions.getValue(it).value == null }) {
        if (key in held) continue
        val decision = decisions.getValue(key)
        val value = decision.value
        val phone = local[key]
        val remote = web[key]
        val parent = (value ?: remote)?.parent()
        val deleteChild = value == null && parent in waitingForChildren
        if (parent != null && !deleteChild && (parent in held && parent !in uploadOnly || decisions[parent]?.value == null)) {
            held[key] = "Client requires review"
            continue
        }
        if (phone != value) {
            writeValue(key, value)
            when {
                decision.displaced.isNotEmpty() -> report.corrections += key
                value != remote && remote != null -> report.merges += key
                value == remote -> report.downloads += key
            }
        }
        for (field in decision.displaced) {
            fun describe(row: CatalogueFields?) = if (field == "record") row?.payload() ?: "Deleted"
                else row?.get(field)?.toString() ?: "Empty"
            sync().insert(Correction(record = key, field = field, local = describe(phone), web = describe(remote)))
        }
        if (base[key]?.revision != refs[key]?.revision)
            advance(download.owner.id, key, payloads[key], download.generations[key], refs[key]?.revision)
        if (value == remote) {
            val saves = pending[key].orEmpty().mapTo(mutableSetOf()) { it.operation }
            sync().resolve(key, saves, if (decision.displaced.isEmpty()) "converged" else "web", state.queued)
        } else if (!download.writable) {
            held[key] = "Catalogue write permission required"
            if (remote != null && value != null) uploadOnly += key
        } else send[key] = value
    }
    association().record(download, download.generations.filterKeys { it !in held && it in decisions }, emptyMap())
    if (!allowSend) return@withTransaction null
    for ((key,value) in send) {
        val parentKey = (value ?: web[key])?.parent()
        val parent = if (parentKey == null) null else {
            val ref = refs[parentKey]
            if (ref == null || parentKey in held && !(value == null && parentKey in waitingForChildren)) {
                held[key] = "Awaiting client"
                continue
            }
            CatalogueParent(ref.serverId, download.generations.getValue(parentKey), ref.revision)
        }
        val command = catalogueCommand(download.identity,key,value,download.generations[key],refs[key]?.revision,parent)
        val previous = status().latest(key)
        if (previous?.outcome != null && previous.command().copy(operation = command.operation) == command) {
            val result = JSONObject(previous.outcome)
            if (result.getString("status") == "REJECTED") {
                held[key] = result.optString("reason","Review catalogue edit")
                continue
            }
        }
        return@withTransaction freeze(key,command,value?.payload(),pending[key].orEmpty().mapTo(mutableSetOf()) { it.operation })
    }
    null
}
