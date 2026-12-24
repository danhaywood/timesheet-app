package com.danhaywood.timesheetapp

import androidx.room.*
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

internal enum class SetupState { Pending, Legacy, Installed }

@Entity(tableName = "installation")
internal data class Installation(
    @PrimaryKey val id: Int = 1,
    val state: SetupState,
    val owner: String? = null
)

@Entity(tableName = "catalogue_baseline", primaryKeys = ["owner", "record"])
internal data class AgreedRecord(
    val owner: String, val record: String, val revision: Long, val payload: String, val format: Int = 1
)

internal val setupMigration = object : Migration(14, 15) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("""CREATE TABLE installation (
            id INTEGER NOT NULL PRIMARY KEY, state TEXT NOT NULL, owner TEXT)""")
        db.execSQL("""CREATE TABLE catalogue_baseline (
            owner TEXT NOT NULL, record TEXT NOT NULL, revision INTEGER NOT NULL,
            payload TEXT NOT NULL, format INTEGER NOT NULL, PRIMARY KEY(owner, record))""")
        db.execSQL("INSERT INTO installation VALUES (1, 'Legacy', NULL)")
    }
}

internal val newInstallation = object : RoomDatabase.Callback() {
    override fun onCreate(db: SupportSQLiteDatabase) {
        db.execSQL("INSERT INTO installation VALUES (1, 'Pending', NULL)")
    }
}

@Dao
internal interface InstallationDao {
    @Query("SELECT * FROM installation WHERE id = 1")
    suspend fun read(): Installation

    @Query("SELECT * FROM catalogue_baseline ORDER BY record")
    suspend fun baseline(): List<AgreedRecord>

    @Query("""SELECT EXISTS(SELECT 1 FROM clients) OR EXISTS(SELECT 1 FROM projects)
        OR EXISTS(SELECT 1 FROM project_aliases) OR EXISTS(SELECT 1 FROM retired_clients)
        OR EXISTS(SELECT 1 FROM tickets) OR EXISTS(SELECT 1 FROM allocations)
        OR EXISTS(SELECT 1 FROM pending_edits) OR EXISTS(SELECT 1 FROM server_references)
        OR EXISTS(SELECT 1 FROM week_owners) OR EXISTS(SELECT 1 FROM catalogue_baseline)""")
    suspend fun populated(): Boolean

    @Update suspend fun update(row: AgreedRecord)
    @Insert suspend fun insert(rows: List<AgreedRecord>)
    @Update suspend fun update(row: Installation)
}

internal suspend fun TimesheetDatabase.install(snapshot: SetupCatalogue) = withTransaction {
    val dao = installation()
    val current = dao.read()
    val owner = snapshot.owner.id
    // A retry after losing the commit acknowledgement must never replay the import.
    if (current.state == SetupState.Installed && current.owner == owner) return@withTransaction
    check(current.state == SetupState.Pending && !dao.populated()) { "Installation is not empty" }
    identities().insert(snapshot.owner)
    for (client in snapshot.clients) projects().insert(client)
    for (project in snapshot.projects) projects().insert(project)
    for (alias in snapshot.aliases) projects().insert(alias)
    for (ticket in snapshot.tickets) tickets().insert(ticket)
    identities().insert(snapshot.references)
    val values = snapshot.agreedValues()
    check(values.keys == snapshot.references.map { it.record }.toSet())
    dao.insert(snapshot.references.map { AgreedRecord(owner, it.record, it.revision, values.getValue(it.record)) })
    dao.update(Installation(state = SetupState.Installed, owner = owner))
}
