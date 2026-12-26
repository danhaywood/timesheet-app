package com.danhaywood.timesheetapp

import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import timesheet.shared.CatalogueIdentity
import timesheet.shared.MyCatalogueRequest

internal data class RemovedGeneration(val record: String, val generation: String, val client: String?)

internal class CatalogueDownload(
    val identity: CatalogueIdentity,
    val snapshot: SetupCatalogue,
    val generations: Map<String, String>,
    val deletions: List<RemovedGeneration>,
    val writable: Boolean = false, val colours: Map<String,String> = emptyMap()
) {
    val owner get() = snapshot.owner
    val projects get() = snapshot.projects
    val clients get() = snapshot.clients
    val tickets get() = snapshot.tickets
}

internal suspend fun downloadCatalogue(
    origin: String, owner: WeekOwner, transport: MobileTransport
): CatalogueDownload = withContext(Dispatchers.IO) {
    try {
        val data = MyCatalogueRequest.decode(transport.read(origin, MyCatalogueRequest.body()))
        if (data.ownerId != owner.id) throw CheckException(CheckFailure.WrongOwner)
        val identity = CatalogueIdentity(origin, owner.id, data.datasetId, data.restoreId)
        val generations = mutableMapOf<String, String>()
        val refs = mutableListOf<ServerReference>()
        fun record(kind: String, key: String, revision: Long, generation: String): String {
            val record = "$kind/$key"
            generations[record] = generation
            refs += ServerReference(owner.id, record, key, revision)
            return UUID.randomUUID().toString()
        }
        val clients = data.clients!!.requireNoNulls().map {
            ClientRow(record("client", it.clientCode, it.revision, it.generation), it.name, it.name.nameKey(),
                it.included, it.ticketPrefix, it.ticketPolicy, it.clientCode)
        }
        val ids = clients.associate { it.code to it.id }
        val aliases = mutableListOf<AliasRow>()
        val projects = data.projects!!.requireNoNulls().map {
            val id = record("project", it.projectCode, it.revision, it.generation)
            it.aliases!!.requireNoNulls().forEachIndexed { index, alias ->
                aliases += AliasRow(id, alias.value.nameKey(), alias.value, index)
            }
            ProjectRow(id, it.name, 0xff000000.toInt() or it.colour.drop(1).toInt(16),
                it.palettePosition, it.active, it.name.nameKey(), ids.getValue(it.clientCode),
                it.description, it.projectCode)
        }
        val tickets = data.tickets!!.requireNoNulls().map {
            TicketRow(record("ticket", it.ticketNumber, it.revision, it.generation), ids.getValue(it.clientCode),
                it.ticketNumber, it.ticketNumber.lowercase(), it.summary.orEmpty(), it.description.orEmpty(),
                it.summary == null, it.description == null)
        }
        val removed = data.deletions!!.requireNoNulls().map {
            RemovedGeneration(it.kind.lowercase() + "/" + it.key, it.generation, it.clientCode)
        }
        val snapshot = SetupCatalogue(AndroidWeek(owner, clients, projects, aliases, tickets, emptyList(), refs))
        CatalogueDownload(identity, snapshot, generations, removed, data.writable,
            data.projects!!.requireNoNulls().associate { it.projectCode to it.colour })
    } catch (e: CancellationException) {
        throw e
    } catch (e: CheckException) {
        if (e.reason == CheckFailure.Denied) throw CheckException(CheckFailure.CatalogueDenied)
        throw e
    } catch (_: Exception) {
        throw CheckException(CheckFailure.Invalid)
    }
}
