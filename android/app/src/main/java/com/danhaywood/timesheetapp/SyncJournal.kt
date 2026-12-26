package com.danhaywood.timesheetapp

import androidx.room.*
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.json.Json
import timesheet.shared.CatalogueCommand
import timesheet.shared.CatalogueReceipt

// The immutable envelope and exact covered logical saves survive loss of a reply.
@Entity(tableName = "catalogue_attempt")
internal data class Attempt(
    @PrimaryKey val operation: String, val record: String, val envelope: String,
    val payload: String?, val saves: String, val outcome: String? = null
) {
    fun command() = Json.decodeFromString(CatalogueCommand.serializer(), envelope)
    fun operations() = saves.split(',').filter(String::isNotEmpty).toSet()
}

@Entity(tableName = "catalogue_resolution", primaryKeys = ["logical", "record"])
internal data class Resolution(val logical: String, val record: String, val outcome: String)

@Entity(tableName = "catalogue_correction")
internal data class Correction(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val record: String, val field: String, val local: String, val web: String,
    val time: Long = System.currentTimeMillis()
)

internal val journalMigration = object : Migration(16, 17) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("""CREATE TABLE catalogue_attempt (operation TEXT NOT NULL PRIMARY KEY,
            record TEXT NOT NULL, envelope TEXT NOT NULL, payload TEXT, saves TEXT NOT NULL, outcome TEXT)""")
        db.execSQL("""CREATE TABLE catalogue_resolution (logical TEXT NOT NULL, record TEXT NOT NULL,
            outcome TEXT NOT NULL, PRIMARY KEY(logical,record))""")
        db.execSQL("""CREATE TABLE catalogue_correction (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
            record TEXT NOT NULL, field TEXT NOT NULL, local TEXT NOT NULL, web TEXT NOT NULL, time INTEGER NOT NULL)""")
    }
}

@Dao
internal interface SyncDao {
    @Insert suspend fun insert(attempt: Attempt)
    @Update suspend fun update(attempt: Attempt)
    @Insert suspend fun insert(correction: Correction)
    @Insert suspend fun insert(part: Resolution)
    @Query("SELECT * FROM catalogue_correction ORDER BY id DESC") fun history(): Flow<List<Correction>>
    @Query("SELECT * FROM catalogue_attempt WHERE outcome IS NULL ORDER BY rowid") suspend fun uncertain(): List<Attempt>
    @Query("SELECT * FROM catalogue_resolution WHERE logical IN (SELECT operation FROM pending_edits)")
    suspend fun resolved(): List<Resolution>
    @Query("UPDATE pending_edits SET delivery='Live' WHERE operation=:logical AND delivery IN ('Waiting','Live')")
    suspend fun lock(logical: String): Int
    @Query("DELETE FROM pending_edits WHERE operation=:logical AND delivery='Live'")
    suspend fun complete(logical: String)
    @Upsert suspend fun save(base: AgreedRecord)
    @Upsert suspend fun save(ref: ServerReference)
    @Query("DELETE FROM catalogue_baseline WHERE record=:key") suspend fun dropBase(key: String)
    @Query("DELETE FROM server_references WHERE record=:key") suspend fun dropRef(key: String)
    @Query("DELETE FROM catalogue_evidence WHERE record=:key") suspend fun dropEvidence(key: String)
    @Query("SELECT DISTINCT projectId FROM allocations") suspend fun usedProjects(): List<String>
    @Query("DELETE FROM projects WHERE id=:id AND NOT EXISTS (SELECT 1 FROM allocations WHERE projectId=:id)")
    suspend fun removeProject(id: String): Int
    @Query("DELETE FROM retired_clients WHERE code=:code") suspend fun restoreClient(code: String)
    @Query("DELETE FROM catalogue_deletions") suspend fun clearMarkers()
    @Update suspend fun update(association: Association)
}

internal suspend fun SyncDao.resolve(key: String, saves: Set<String>, outcome: String, rows: List<PendingRow>) {
    if (saves.isEmpty()) return
    for (logical in saves) {
        check(lock(logical) == 1)
        insert(Resolution(logical, key, outcome))
    }
    val done = resolved().groupBy({ it.logical }, { it.record })
    for (row in rows.filter { it.operation in saves }) {
        if (done.getValue(row.operation).containsAll(row.edit().targets)) complete(row.operation)
    }
}

internal suspend fun TimesheetDatabase.freeze(record: String, command: CatalogueCommand,
    payload: String?, saves: Set<String>): Attempt {
    saves.forEach { check(sync().lock(it) == 1) }
    return Attempt(command.operation, record, Json.encodeToString(CatalogueCommand.serializer(), command),
        payload, saves.joinToString(",")).also { sync().insert(it) }
}

internal suspend fun TimesheetDatabase.advance(owner: String, key: String,
    payload: String?, generation: String?, revision: Long?) {
    if (payload == null) {
        sync().dropBase(key)
        sync().dropRef(key)
        sync().dropEvidence(key)
    } else {
        val version = requireNotNull(revision)
        sync().save(AgreedRecord(owner, key, version, payload))
        sync().save(ServerReference(owner, key, key.substringAfter('/'), version))
        association().save(listOf(Evidence(key, requireNotNull(generation), null)))
    }
}

// Network decoding has already checked every receipt identity and revision precondition.
internal suspend fun TimesheetDatabase.finish(attempt: Attempt, receipt: CatalogueReceipt) = withTransaction {
    check(association().read()?.identity()?.let {
        it.datasetId == receipt.datasetId && it.restoreId == receipt.restoreId && it.ownerId == receipt.ownerId
    } == true)
    check(receipt.operation == attempt.operation)
    if (attempt !in sync().uncertain()) return@withTransaction
    sync().update(attempt.copy(outcome = Json.encodeToString(CatalogueReceipt.serializer(), receipt)))
    if (receipt.accepted) {
        val base = installation().baseline().find { it.record == attempt.record }
        if (base == null || base.revision <= requireNotNull(receipt.revision)) {
            advance(receipt.ownerId, attempt.record, attempt.payload, receipt.generation, receipt.revision)
        }
        sync().resolve(attempt.record, attempt.operations(), attempt.operation, pending().all())
    }
}
