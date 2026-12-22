package com.danhaywood.timesheetapp

import androidx.room.*
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Entity(tableName = "week_owners")
internal data class WeekOwner(
    @PrimaryKey val id: String, val revision: Long, val name: String, val active: Boolean,
    val incrementSeconds: Long, val wholeMinutes: Boolean
)

// Keep base revisions even across local deletion and Undo. Keys match pending record keys.
@Entity(tableName = "server_references", primaryKeys = ["owner", "record"],
    indices = [Index("owner", "serverId", unique = true)])
internal data class ServerReference(
    val owner: String, val record: String, val serverId: String, val revision: Long
)

@Dao
internal interface IdentityDao {
    @Insert suspend fun insert(owner: WeekOwner)
    @Insert suspend fun insert(references: List<ServerReference>)
    @Query("SELECT * FROM week_owners") suspend fun owners(): List<WeekOwner>
    @Query("SELECT * FROM server_references WHERE owner = :owner")
    suspend fun references(owner: String): List<ServerReference>
}

// Android currently has one local timeline and one trusted owner.
internal suspend fun IdentityDao.base(): Map<String, ServerReference> {
    val owners = owners()
    if (owners.isEmpty()) return emptyMap()
    return references(owners.single().id).associateBy { it.record }
}

internal val alignmentMigration = object : Migration(10, 11) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE clients ADD COLUMN ticketPolicy TEXT")
        db.execSQL("ALTER TABLE tickets ADD COLUMN nullTitle INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE tickets ADD COLUMN nullDescription INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE allocations ADD COLUMN unscheduledSeconds INTEGER")
        db.execSQL("ALTER TABLE allocations ADD COLUMN nullNotes INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE activity_tickets ADD COLUMN allocatedSeconds INTEGER")
        db.execSQL("""CREATE TABLE week_owners (
            id TEXT NOT NULL PRIMARY KEY, revision INTEGER NOT NULL, name TEXT NOT NULL,
            active INTEGER NOT NULL, incrementSeconds INTEGER NOT NULL, wholeMinutes INTEGER NOT NULL)""")
        db.execSQL("""CREATE TABLE server_references (
            owner TEXT NOT NULL, record TEXT NOT NULL, serverId TEXT NOT NULL, revision INTEGER NOT NULL,
            PRIMARY KEY(owner, record))""")
        db.execSQL("CREATE UNIQUE INDEX index_server_references_owner_serverId ON server_references(owner, serverId)")
    }
}
