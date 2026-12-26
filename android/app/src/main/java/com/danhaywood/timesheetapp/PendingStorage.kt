package com.danhaywood.timesheetapp

import androidx.room.*
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import org.json.JSONArray
import org.json.JSONObject

private fun encode(records: Map<String, String>) =
    JSONObject(records.toSortedMap().mapValues { JSONObject(it.value) }).toString()

internal enum class Delivery { Waiting, Sent, Conflict, Live }

@Entity(tableName = "pending_edits")
internal data class PendingRow(
    @PrimaryKey(autoGenerate = true) val sequence: Long = 0,
    val operation: String = UUID.randomUUID().toString(),
    val delivery: Delivery = Delivery.Waiting,
    val original: String,
    val replacement: String,
    val reapply: String? = null
) {
    fun edit() = PendingEdit(decode(original), decode(replacement))

    private fun decode(text: String): Map<String, String> {
        val records = JSONObject(text)
        return records.keys().asSequence().associateWith { records.getJSONObject(it).toString() }
    }
}

@Dao
internal abstract class PendingDao {
    @Query("SELECT * FROM pending_edits ORDER BY sequence")
    abstract suspend fun all(): List<PendingRow>

    @Query("SELECT COUNT(*) FROM pending_edits")
    abstract fun count(): Flow<Int>

    @Query("SELECT * FROM pending_edits ORDER BY sequence LIMIT 1")
    abstract suspend fun head(): PendingRow?

    @Query("SELECT * FROM pending_edits ORDER BY sequence DESC LIMIT 1")
    protected abstract suspend fun tail(): PendingRow?

    @Query("SELECT * FROM pending_edits WHERE sequence < :sequence ORDER BY sequence DESC LIMIT 1")
    protected abstract suspend fun previous(sequence: Long): PendingRow?

    @Insert protected abstract suspend fun insert(row: PendingRow)
    @Update protected abstract suspend fun update(row: PendingRow)
    @Delete protected abstract suspend fun delete(row: PendingRow)

    // Undo can leave ticket-only rows between an entry and its inverse.
    // Never move an activity ahead of a ticket it needs, or cross a frozen row.
    private suspend fun historyTarget(next: PendingEdit): PendingRow? {
        var row = tail() ?: return null
        if (row.reapply == null || next.targets.any { !it.startsWith("entry/") }) return row
        val signature = next.signature()
        val dependencies = buildSet {
            for (value in next.after.values) {
                val links = JSONObject(value).getJSONArray("ticketNumbers")
                for (index in 0 until links.length()) {
                    add("ticket/" + links.getString(index))
                }
            }
        }
        while (row.delivery == Delivery.Waiting && row.reapply != null && row.reapply != signature) {
            if (row.edit().targets.any { !it.startsWith("ticket/") || it in dependencies }) return null
            row = previous(row.sequence) ?: return null
        }
        return row
    }

    // Always called inside the transaction that changes the corresponding records.
    suspend fun record(change: PendingEdit, restoring: Boolean = false, correction: PendingRow? = null) {
        if (change.targets.isEmpty()) return
        val next = change.changedOnly()
        val last = correction ?: if (restoring) historyTarget(next) else tail()
        // Undo retains newly saved ticket details. Remember the exact inverse so Redo
        // can restore the same group without absorbing unrelated activity edits.
        val merged = when {
            last == null -> null
            last.delivery == Delivery.Waiting && last.reapply == next.signature() -> {
                val retained = last.edit()
                PendingEdit(retained.before + next.before, retained.after + next.after)
            }
            else -> last.edit().combine(next, correction == null && last.delivery != Delivery.Waiting)
        }
        val result = merged ?: next
        if (result.targets.isEmpty()) {
            delete(checkNotNull(last))
            return
        }
        val original = encode(result.before)
        val replacement = encode(result.after)
        if (merged == null) insert(PendingRow(original = original, replacement = replacement))
        else {
            val ticketOnly = result.targets.all { it.startsWith("ticket/") }
            val inverse = if (ticketOnly && next.targets.all { it.startsWith("entry/") })
                PendingEdit(next.after, next.before).signature() else null
            update(checkNotNull(last).copy(original = original, replacement = replacement, reapply = inverse))
        }
    }

    private fun PendingEdit.signature() = JSONArray().put(encode(before)).put(encode(after)).toString()

    // Local delivery simulator. Only the oldest operation can be outstanding.
    @Transaction
    open suspend fun dispatch(): PendingRow? {
        val first = head() ?: return null
        return when (first.delivery) {
            Delivery.Waiting -> first.copy(delivery = Delivery.Sent).also { update(it) }
            Delivery.Sent -> first
            Delivery.Conflict, Delivery.Live -> null
        }
    }

    @Query("DELETE FROM pending_edits WHERE operation = :id AND delivery = 'Sent'")
    abstract suspend fun acknowledge(id: String): Int

    @Query("UPDATE pending_edits SET delivery = 'Conflict' WHERE operation = :id AND delivery = 'Sent'")
    abstract suspend fun conflict(id: String): Int

    // Explicitly re-submit local values against a simulated fresh base.
    @Transaction
    open suspend fun keepLocal(id: String) {
        val first = checkNotNull(head())
        require(first.operation == id && first.delivery == Delivery.Conflict)
        update(first.copy(operation = UUID.randomUUID().toString(), delivery = Delivery.Waiting))
    }
}

internal fun Client.snapshot() = mapOf("client/$code" to JSONObject()
    .put("code", code).put("name", name).put("included", included).put("ticketPolicy", ticketPolicy).put("ticketPrefix", ticketPrefix ?: JSONObject.NULL).toString())

internal fun Project.snapshot(position: Int) = mapOf("project/$code" to JSONObject()
    .put("code", code).put("name", name).put("clientCode", client?.code).put("argb", argb)
    .put("position", position).put("active", active).put("aliases", JSONArray(aliases))
    .put("description", description ?: JSONObject.NULL).toString())

internal fun Ticket.snapshot() = mapOf("ticket/$number" to JSONObject()
    .put("clientId", clientId.toString()).put("number", number)
    .put("title", if (nullTitle && title.isEmpty()) JSONObject.NULL else title)
    .put("description", if (nullDescription && description.isEmpty()) JSONObject.NULL else description).toString())

internal fun dayRecords(date: String, entries: List<Allocation>, tickets: List<Ticket>, catalogue: Map<UUID, Ticket> = tickets.associateBy { it.id }) =
    buildMap {
        for (ticket in tickets) putAll(ticket.snapshot())
        for (entry in entries) {
            val numbers = JSONArray(entry.links.map { catalogue.getValue(it.ticketId).number })
            put("entry/${entry.id}", JSONObject().put("date", date)
                .put("projectCode", entry.project.code).put("start", entry.start)
                .put("end", entry.end)
                .put("description", if (entry.nullNotes && entry.description.isEmpty()) JSONObject.NULL else entry.description)
                .put("ticketNumbers", numbers).put("ready", entry.ready).toString())
        }
    }

// Freeze the last observed server base alongside each affected local value.
// Unmapped records retain their original JSON shape for legacy coalescing and Redo.
internal suspend fun TimesheetDatabase.record(change: PendingEdit, restoring: Boolean = false,
    references: Map<String, ServerReference>? = null) {
    if (change.targets.isEmpty()) return
    // Only successful local edits reach this transaction. Queue maintenance
    // and inbound updates must never schedule another upload.
    val state = syncState()
    val reasons = JSONObject(state.reasons)
    change.targets.forEach { reasons.remove(it) }
    val scheduled = state.edited(System.currentTimeMillis()).copy(reasons = reasons.toString())
    val base = references ?: identities().base()
    if (base.isEmpty()) {
        status().save(scheduled)
        return pending().record(change, restoring)
    }
    fun JSONObject.attach(key: String, field: String = "base") {
        val ref = base[key] ?: return
        put(field, JSONObject().put("owner", ref.owner).put("id", ref.serverId).put("revision", ref.revision))
    }
    fun enrich(records: Map<String, String>) = records.mapValues { (key, text) ->
        val value = JSONObject(text)
        value.attach(key)
        if (key.startsWith("entry/")) {
            value.attach("day/" + value.getString("date"), "dayBase")
        }
        value.toString()
    }
    val edit = PendingEdit(enrich(change.before), enrich(change.after))
    val key = edit.targets.singleOrNull()
    val correction = if (key == null || restoring) null else rejectedSave(key)
    status().save(scheduled)
    pending().record(edit, restoring, correction)
}

// Amend only a single-record logical save after a definitive refusal. The immutable
// command and receipt remain in the journal. An uncertain delivery stays locked.
private suspend fun TimesheetDatabase.rejectedSave(key: String): PendingRow? {
    val saved = pending().all().lastOrNull { key in it.edit().targets } ?: return null
    val resolved = sync().resolved().filter { it.logical == saved.operation }.map { it.record }.toSet()
    val edit = saved.edit()
    if (edit.targets - resolved != setOf(key)) return null
    // Resolved parts retain their journal entries and must never be dispatched again.
    val row = if (resolved.isEmpty()) saved else saved.copy(
        original = encode(edit.before - resolved), replacement = encode(edit.after - resolved))
    if (row.delivery == Delivery.Waiting && key in syncState().held()) return row
    if (row.delivery != Delivery.Live) return null
    if (key.startsWith("entry/")) {
        val id = key.substringAfter('/')
        val attempt = status().latestBooking(syncState().scope,id) ?: return null
        val result = attempt.outcome ?: return null
        val parts = JSONObject(attempt.parts)
        if (parts.length() == 1 && row.operation in parts.getJSONObject(id).getString("saves").split(',') &&
            JSONObject(result).getString("status") == "invalid") return row
    } else {
        val attempt = status().latest(key) ?: return null
        val result = attempt.outcome ?: return null
        if (row.operation in attempt.operations() && JSONObject(result).getString("status") == "REJECTED") return row
    }
    return null
}
