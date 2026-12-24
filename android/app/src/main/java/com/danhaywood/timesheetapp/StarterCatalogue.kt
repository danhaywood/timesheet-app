package com.danhaywood.timesheetapp

import androidx.room.RoomDatabase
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
        db.execSQL("UPDATE installation SET state='Legacy'")
        var position = 0
        for ((client, names) in starterProjects) {
            val clientId = UUID.randomUUID().toString()
            val policy = if (client == "DSP") "ITEMISED" else "OPTIONAL"
            db.execSQL("""INSERT INTO clients(id, name, nameKey, included, code, ticketPrefix, ticketPolicy)
                VALUES (?, ?, ?, ?, ?, ?, ?)""",
                arrayOf<Any?>(clientId, client, client.nameKey(), if (client == "Home") 0 else 1,
                    client.businessCode(), defaultTicketPrefix(client), policy))
            for (name in names) {
                val argb = Project.entries[position % Project.entries.size].argb
                db.execSQL("""INSERT INTO projects(id, name, nameKey, argb, position, clientId, code)
                    VALUES (?, ?, ?, ?, ?, ?, ?)""",
                    arrayOf<Any>(UUID.randomUUID().toString(), name, name.nameKey(), argb, position++, clientId, name.businessCode()))
            }
        }
    }
}
