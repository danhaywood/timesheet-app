package com.danhaywood.timesheetapp

import androidx.room.*

@Entity(tableName = "week_owners")
internal data class WeekOwner(
    @PrimaryKey val id: String, val revision: Long, val name: String, val active: Boolean,
    val incrementSeconds: Long, val wholeMinutes: Boolean,
    @ColumnInfo(defaultValue = "1") val recordsTimes: Boolean = true
)

// Keep base revisions even across local deletion and Undo. Keys match pending record keys.
@Entity(tableName = "server_references", primaryKeys = ["owner", "record"],
    indices = [Index("owner", "serverId")])
internal data class ServerReference(
    val owner: String, val record: String, val serverId: String, val revision: Long
)

@Dao
internal interface IdentityDao {
    @Query("SELECT id FROM week_owners UNION SELECT owner FROM server_references")
    suspend fun ownerIds(): List<String>

    @Update suspend fun update(reference: ServerReference)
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
