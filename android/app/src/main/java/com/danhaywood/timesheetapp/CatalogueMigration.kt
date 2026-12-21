package com.danhaywood.timesheetapp

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

// The v4 starter migration still uses the historical codes so it can match existing rows.
internal fun String.upgradedProjectCode(): String = when (val code = displayName().uppercase()) {
    "BA-CM (MAINT)" -> "BA-CM (MNT)"
    "BA-CM (ADMIN)" -> "BA_CM (ADM)"
    else -> code
}

private class CodeSet(private val limit: Int) {
    private val keys = mutableSetOf<String>()

    fun claim(code: String): String {
        var n = 1
        while (true) {
            val suffix = if (n == 1) "" else "-$n"
            val prefix = code.take(limit - suffix.length).dropLastWhile { it.isHighSurrogate() }.trimEnd()
            val value = prefix + suffix
            if (keys.add(value.lowercase())) return value
            n++
        }
    }
}

// Room wraps this data-only upgrade in one transaction. Remove the unique indexes
// while rewriting keys so a later row cannot block a rename into its old slot.
internal val catalogueMigration = object : Migration(6, 7) {
    override fun migrate(db: SupportSQLiteDatabase) {
        val projects = CodeSet(100)
        val rows = db.query("SELECT id, name FROM projects ORDER BY position, id").use { cursor ->
            buildList {
                while (cursor.moveToNext()) add(cursor.getString(0) to cursor.getString(1))
            }
        }
        db.execSQL("DROP INDEX index_projects_nameKey")
        for ((id, name) in rows) {
            val code = projects.claim(name.upgradedProjectCode())
            db.execSQL("UPDATE projects SET name = ?, nameKey = ? WHERE id = ?", arrayOf(code, code.nameKey(), id))
        }
        db.execSQL("CREATE UNIQUE INDEX index_projects_nameKey ON projects(nameKey)")

        val numbers = mutableMapOf<String, CodeSet>()
        val tickets = db.query("SELECT id, clientId, number FROM tickets ORDER BY rowid").use { cursor ->
            buildList {
                while (cursor.moveToNext()) add(Triple(cursor.getString(0), cursor.getString(1), cursor.getString(2)))
            }
        }
        db.execSQL("DROP INDEX index_tickets_clientId_numberKey")
        for ((id, client, old) in tickets) {
            val number = numbers.getOrPut(client) { CodeSet(255) }.claim(old.ticketNumber())
            db.execSQL("UPDATE tickets SET number = ?, numberKey = ? WHERE id = ?",
                arrayOf(number, number.lowercase(), id))
        }
        db.execSQL("CREATE UNIQUE INDEX index_tickets_clientId_numberKey ON tickets(clientId, numberKey)")
    }
}
