package com.danhaywood.timesheetapp

import androidx.room.withTransaction
import java.util.UUID
import org.json.JSONArray
import org.json.JSONObject

// Compare values independently of JSON key order, retaining nulls and alias order.
internal fun fields(payload: String): CatalogueFields {
    val json = JSONObject(payload)
    return json.keys().asSequence().associateWith { key ->
        when (val value = json.get(key)) {
            JSONObject.NULL -> null
            is JSONArray -> List(value.length()) { value.getString(it) }
            else -> value
        }
    }
}

internal fun String.catalogueKey() = substringBefore('/') in setOf("client", "project", "ticket")

internal suspend fun TimesheetDatabase.refreshCatalogue(snapshot: SetupCatalogue,
    held: Map<String, String> = emptyMap()): CataloguePlan = withTransaction {
    val owner = snapshot.owner.id
    val dao = installation()
    check(dao.read() == Installation(state = SetupState.Installed, owner = owner))
    check(identities().ownerIds() == listOf(owner) && identities().owners().single().id == owner)
    val refs = identities().references(owner).filter { it.record.catalogueKey() }.associateBy { it.record }
    val agreed = dao.baseline().associate { row ->
        check(row.owner == owner && row.format == 1)
        check(refs[row.record] == ServerReference(owner, row.record, row.record.substringAfter('/'), row.revision))
        row.record to CatalogueVersion(row.revision, fields(row.payload))
    }
    check(agreed.keys == refs.keys)

    val projects = projects()
    val local = SetupCatalogue(AndroidWeek(snapshot.owner, projects.clients(), projects.projects(),
        projects.aliases(), tickets().all(), emptyList(), emptyList()))
    val working = local.agreedValues().mapValues { fields(it.value) }
    val protected = pending().all().flatMap { it.edit().targets }.filter { it.catalogueKey() }.toMutableSet()
    projects.reservedCodes().mapTo(protected) { "client/$it" }
    val payloads = snapshot.agreedValues()
    val incoming = snapshot.references.associate {
        it.record to CatalogueVersion(it.revision, fields(payloads.getValue(it.record)))
    }
    check(incoming.keys == payloads.keys)
    val eligible = planCatalogue(agreed - held.keys, working - held.keys, incoming - held.keys, protected)
        .resolveClientNames(local.clients, snapshot.clients, incoming)
    val plan = eligible.copy(deferred = eligible.deferred + held)

    // Downloaded UUIDs are temporary. Translate every foreign key before writing.
    val clientsByCode = local.clients.associateBy { it.code }
    // Free changing names before assigning any of them, including swaps and longer cycles.
    for (client in snapshot.clients) {
        val current = clientsByCode[client.code] ?: continue
        if ("client/" + client.code in plan.updates && current.nameKey != client.nameKey)
            projects.update(current.copy(nameKey = UUID.randomUUID().toString()))
    }
    val clientIds = snapshot.clients.associate { client ->
        val current = clientsByCode[client.code]
        val id = current?.id ?: client.id
        if (plan.accepts("client/" + client.code)) {
            if (current == null) projects.insert(client) else projects.update(client.copy(id = id))
        }
        client.id to id
    }
    val projectsByCode = local.projects.associateBy { it.code }
    val aliases = snapshot.aliases.groupBy { it.projectId }
    for (project in snapshot.projects) {
        if (!plan.accepts("project/" + project.code)) continue
        val current = projectsByCode[project.code]
        val row = project.copy(id = current?.id ?: project.id,
            clientId = clientIds.getValue(requireNotNull(project.clientId)))
        if (current == null) projects.insert(row) else {
            projects.update(row)
            projects.clearAliases(row.id)
        }
        for (alias in aliases[project.id].orEmpty()) projects.insert(alias.copy(projectId = row.id))
    }
    val ticketsByNumber = local.tickets.associateBy { it.number.ticketKey() }
    for (ticket in snapshot.tickets) {
        if (!plan.accepts("ticket/" + ticket.number)) continue
        val current = ticketsByNumber[ticket.number.ticketKey()]
        val row = ticket.copy(id = current?.id ?: ticket.id, clientId = clientIds.getValue(ticket.clientId))
        if (current == null) tickets().insert(row) else tickets().update(row)
    }
    for (ref in snapshot.references) {
        if (!plan.accepts(ref.record)) continue
        val row = AgreedRecord(owner, ref.record, ref.revision, payloads.getValue(ref.record))
        if (ref.record in plan.additions) {
            identities().insert(listOf(ref))
            dao.insert(listOf(row))
        } else {
            identities().update(ref)
            dao.update(row)
        }
    }
    plan
}

// A held name blocks its next claimant, which in turn must retain its own name.
private fun CataloguePlan.resolveClientNames(
    local: List<ClientRow>, remote: List<ClientRow>, incoming: Map<String, CatalogueVersion>
): CataloguePlan {
    val holders = local.associate { it.nameKey to "client/" + it.code }
    val blocked = mutableMapOf<String, String>()
    do {
        val previous = blocked.size
        for (client in remote) {
            val key = "client/" + client.code
            val holder = holders[client.nameKey] ?: continue
            if (accepts(key) && holder != key && (holder !in updates || holder in blocked))
                blocked[key] = "Client name already in use"
        }
    } while (blocked.size > previous)
    if (blocked.isEmpty()) return this
    for (key in additions + updates) {
        val client = incoming.getValue(key).fields["clientCode"] ?: continue
        val parent = "client/$client"
        if (parent in blocked && parent in additions) blocked[key] = "Client identity unresolved"
    }
    return copy(additions = additions - blocked.keys, updates = updates - blocked.keys, deferred = deferred + blocked)
}
