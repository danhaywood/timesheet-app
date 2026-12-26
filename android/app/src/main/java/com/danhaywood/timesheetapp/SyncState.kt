package com.danhaywood.timesheetapp

import androidx.room.*
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow
import org.json.JSONObject

// One installation, one working association. A changed scope starts with unknown freshness.
@Entity(tableName = "sync_state")
internal data class SyncState(
    @PrimaryKey val id: Int = 1,
    val scope: String = "",
    val generation: Long = 0,
    val sequence: Long = 0,
    val due: Long? = null,
    val catalogueAt: Long? = null,
    val activitiesAt: Long? = null,
    val completeAt: Long? = null,
    val catalogueWrites: Boolean? = null,
    val activityWrites: Boolean? = null,
    val failure: String? = null,
    val reconnect: Boolean = false,
    val review: Boolean = false,
    val retryAt: Long? = null,
    val failures: Int = 0,
    val reasons: String = "{}",
    val warnings: String = "[]"
) {
    fun held(): Map<String,String> {
        val json = JSONObject(reasons)
        return json.keys().asSequence().associateWith { json.getString(it) }
    }

    fun scoped(key: String) = if (scope == key) this else
        SyncState(scope = key, generation = generation, sequence = sequence, due = due)
}

@Dao
internal interface SyncStateDao {
    @Query("SELECT * FROM sync_state WHERE id=1") suspend fun read(): SyncState?
    @Query("SELECT * FROM sync_state WHERE id=1") fun observe(): Flow<SyncState?>
    @Upsert suspend fun save(state: SyncState)
    @Query("SELECT * FROM pending_edits ORDER BY sequence") fun queue(): Flow<List<PendingRow>>
    @Query("SELECT * FROM catalogue_resolution") fun resolutions(): Flow<List<Resolution>>
    @Query("SELECT * FROM catalogue_evidence") fun exceptions(): Flow<List<Evidence>>
    @Query("SELECT * FROM catalogue_attempt WHERE record=:key ORDER BY rowid DESC LIMIT 1")
    suspend fun latest(key: String): Attempt?
    @Query("SELECT * FROM activity_attempt WHERE scope=:scope AND json_extract(envelope,'$.activityId')=:uuid ORDER BY rowid DESC LIMIT 1")
    suspend fun latestBooking(scope: String, uuid: String): BookingAttempt?
}

internal suspend fun TimesheetDatabase.syncState(): SyncState =
    (status().read() ?: SyncState()).scoped(association().read()?.identity()?.scopeKey().orEmpty())

internal val syncStateMigration = object : Migration(18,19) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("""CREATE TABLE sync_state (id INTEGER NOT NULL PRIMARY KEY,
            scope TEXT NOT NULL, generation INTEGER NOT NULL, sequence INTEGER NOT NULL, due INTEGER,
            catalogueAt INTEGER, activitiesAt INTEGER, completeAt INTEGER, catalogueWrites INTEGER,
            activityWrites INTEGER, failure TEXT, reconnect INTEGER NOT NULL, review INTEGER NOT NULL,
            retryAt INTEGER, failures INTEGER NOT NULL, reasons TEXT NOT NULL, warnings TEXT NOT NULL)""")
    }
}
