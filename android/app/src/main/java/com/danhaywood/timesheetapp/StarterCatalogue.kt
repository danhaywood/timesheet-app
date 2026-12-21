package com.danhaywood.timesheetapp

import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import java.util.UUID

private val originalStarters = linkedMapOf(
    "DSP" to listOf("TDA1", "TDA2"),
    "ECP" to listOf("BA-CM (maint)", "BA-CM (admin)", "BA-CP-EINVFR", "BA-CP-GRANim",
        "BA-CS (incidents)", "BA-M-ESTUIX", "DP-CM-PFMAIN", "DP-CP-UPGDT"),
    "HAL" to listOf("HAL admin", "Causeway"),
    "Home" to listOf("Domestic")
)

internal val starterProjects = originalStarters.mapValues { (_, names) -> names.map { it.upgradedProjectCode() } }

internal val starterCallback = object : RoomDatabase.Callback() {
    override fun onCreate(db: SupportSQLiteDatabase) {
        db.addStarterProjects(starterProjects)
        db.seedTicketPrefixes()
    }
}

// A data-only version change makes the upgrade run exactly once, even after later renames.
internal val starterMigration = object : Migration(4, 5) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.retirePlaceholders()
        db.addStarterProjects(originalStarters)
    }
}

private fun SupportSQLiteDatabase.retirePlaceholders() {
    for (project in Project.entries.filterNot { it == Project.Domestic }) {
        val args = arrayOf(project.id.toString(), project.name, project.argb)
        val untouched = """id = ? AND name = ? AND argb = ? AND clientId IS NULL AND active = 1
            AND NOT EXISTS (SELECT 1 FROM project_aliases WHERE projectId = projects.id)"""
        execSQL("""DELETE FROM projects WHERE $untouched
            AND NOT EXISTS (SELECT 1 FROM allocations WHERE projectId = projects.id)""", args)
        execSQL("UPDATE projects SET active = 0 WHERE $untouched", args)
    }
}

private fun SupportSQLiteDatabase.addStarterProjects(catalogue: Map<String, List<String>>) {
    var position = query("SELECT COALESCE(MAX(position), -1) + 1 FROM projects").use {
        it.moveToFirst()
        it.getInt(0)
    }
    var colour = 0
    for ((client, names) in catalogue) {
        val clientId = query("SELECT id FROM clients WHERE nameKey = ?", arrayOf(client.nameKey())).use {
            if (it.moveToFirst()) it.getString(0) else null
        } ?: UUID.randomUUID().toString().also {
            execSQL("INSERT INTO clients(id, name, nameKey, included) VALUES (?, ?, ?, ?)",
                arrayOf(it, client, client.nameKey(), if (client == "Home") 0 else 1))
        }
        for (name in names) {
            val argb = Project.entries[colour++ % Project.entries.size].argb
            val key = name.nameKey()
            val exists = query("SELECT 1 FROM projects WHERE nameKey = ?", arrayOf(key)).use { it.moveToFirst() }
            if (exists) {
                execSQL("UPDATE projects SET clientId = ? WHERE nameKey = ? AND clientId IS NULL",
                    arrayOf(clientId, key))
            } else {
                execSQL("""INSERT INTO projects(id, name, nameKey, argb, position, clientId)
                    VALUES (?, ?, ?, ?, ?, ?)""",
                    arrayOf(UUID.randomUUID().toString(), name, key, argb, position++, clientId))
            }
        }
    }
}
