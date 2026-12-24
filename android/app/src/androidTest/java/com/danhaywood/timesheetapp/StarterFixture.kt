package com.danhaywood.timesheetapp

import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import java.util.UUID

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
