package com.danhaywood.timesheetapp

import androidx.room.*
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import java.util.UUID
import org.json.JSONObject

@Entity(tableName = "clients", indices = [Index("nameKey", unique = true)])
internal data class ClientRow(
    @PrimaryKey val id: String,
    val name: String,
    val nameKey: String,
    val included: Boolean,
    val ticketPrefix: String?,
    val ticketPolicy: String? = null
) {
    fun client() = Client(UUID.fromString(id), name, included, ticketPrefix, ticketPolicy)
}

internal val prefixMigration = object : Migration(9, 10) {
    override fun migrate(db: SupportSQLiteDatabase) {
        // Early development builds of v9 preceded the grouped Redo column.
        val hasReapply = db.query("SELECT * FROM pending_edits LIMIT 0").use { it.getColumnIndex("reapply") >= 0 }
        if (!hasReapply) db.execSQL("ALTER TABLE pending_edits ADD COLUMN reapply TEXT")
        db.execSQL("ALTER TABLE clients ADD COLUMN ticketPrefix TEXT")
        db.seedTicketPrefixes()

        // Match the new snapshot format for coalescing, leaving dispatched payloads frozen.
        val dsp = db.query("SELECT id FROM clients WHERE nameKey = 'dsp'").use {
            if (it.moveToFirst()) "client/" + it.getString(0) else null
        }
        fun upgrade(payload: String): String {
            val records = JSONObject(payload)
            for (key in records.keys()) {
                if (key.startsWith("client/"))
                    records.getJSONObject(key).put("ticketPrefix", if (key == dsp) "WI#" else JSONObject.NULL)
            }
            return records.toString()
        }
        val sql = """SELECT sequence, original, replacement FROM pending_edits
            WHERE delivery = 'Waiting' AND (original LIKE '{"client%' OR replacement LIKE '{"client%')"""
        val edits = db.query(sql).use { rows ->
            buildList {
                while (rows.moveToNext()) add(arrayOf<Any>(
                    upgrade(rows.getString(1)), upgrade(rows.getString(2)), rows.getLong(0)))
            }
        }
        for (edit in edits) db.execSQL("UPDATE pending_edits SET original=?, replacement=? WHERE sequence=?", edit)
    }
}

internal fun SupportSQLiteDatabase.seedTicketPrefixes() {
    execSQL("UPDATE clients SET ticketPrefix = 'WI#' WHERE nameKey = 'dsp'")
}

internal val directoryMigration = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("""CREATE TABLE clients (
            id TEXT NOT NULL PRIMARY KEY, name TEXT NOT NULL,
            nameKey TEXT NOT NULL, included INTEGER NOT NULL)""")
        db.execSQL("CREATE UNIQUE INDEX index_clients_nameKey ON clients(nameKey)")
        db.execSQL("ALTER TABLE projects ADD COLUMN clientId TEXT REFERENCES clients(id)")
        db.execSQL("CREATE INDEX index_projects_clientId ON projects(clientId)")
        val labels = db.query("SELECT id, client FROM projects WHERE client IS NOT NULL ORDER BY position").use {
            buildList { while (it.moveToNext()) add(it.getString(0) to it.getString(1).displayName()) }
        }
        val ids = mutableMapOf<String, String>()
        for ((projectId, name) in labels) {
            if (name.isEmpty()) continue
            val key = name.nameKey()
            val id = ids.getOrPut(key) {
                val uuid = UUID.randomUUID().toString()
                db.execSQL("INSERT INTO clients VALUES (?, ?, ?, 1)", arrayOf(uuid, name, key))
                uuid
            }
            db.execSQL("UPDATE projects SET clientId = ? WHERE id = ?", arrayOf(id, projectId))
        }
        // API 36 supports DROP COLUMN, keeping child tables and their references intact.
        db.execSQL("ALTER TABLE projects DROP COLUMN client")
        db.query("PRAGMA foreign_key_check").use { check(!it.moveToFirst()) }
    }
}

internal suspend fun ProjectDao.writeClient(before: Client?, draft: Client): PendingEdit? {
    val next = draft.normalised()
    val all = clients().map { it.client() }
    val current = all.find { it.id == next.id }
    if (current == next) return null
    require(current == before && (before == null || before.id == next.id))
    require(next.problem(all) == null)
    val row = ClientRow(next.id.toString(), next.name, next.name.nameKey(), next.included, next.ticketPrefix, next.ticketPolicy)
    if (before == null) insert(row) else update(row)
    return PendingEdit(before?.snapshot().orEmpty(), next.snapshot())
}
