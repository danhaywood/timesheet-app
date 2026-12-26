package com.danhaywood.timesheetapp

import androidx.room.*
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.serialization.json.Json
import timesheet.shared.*

// The installation has one working copy. Keep the previous scope intact on a restore.
@Entity(tableName = "activity_feed")
internal data class FeedState(@PrimaryKey val scope: String, val cursor: String)

internal fun CatalogueIdentity.scopeKey() = listOf(origin, ownerId, datasetId, restoreId).joinToString("|")

@Entity(tableName = "activity_day", primaryKeys = ["scope", "date"])
internal data class DownloadedDay(val scope: String, val date: String, val payload: String) {
    fun day() = Json.decodeFromString(ActivityDay.serializer(), payload)
}

@Entity(tableName = "activity_base", primaryKeys = ["scope", "uuid"])
internal data class BookingBase(val scope: String, val uuid: String, val date: String,
    val revision: Long, val agreed: String?, val issue: String?) {
    fun booking() = agreed?.let { Json.decodeFromString(SyncedBooking.serializer(), it) }
}

@Entity(tableName = "activity_attempt")
internal data class BookingAttempt(@PrimaryKey val operation: String, val scope: String,
    val envelope: String, val parts: String, val outcome: String? = null) {
    fun command() = Json.decodeFromString(ActivityCommand.serializer(), envelope)
}

@Dao
internal interface ActivityDao {
    @Query("SELECT * FROM activity_feed WHERE scope=:scope") suspend fun feed(scope: String): FeedState?
    @Query("SELECT * FROM activity_day WHERE scope=:scope") suspend fun days(scope: String): List<DownloadedDay>
    @Query("SELECT * FROM activity_base WHERE scope=:scope") suspend fun bases(scope: String): List<BookingBase>
    @Query("SELECT * FROM activity_attempt WHERE outcome IS NULL") suspend fun uncertain(): List<BookingAttempt>
    @Query("SELECT * FROM allocations") suspend fun local(): List<AllocationRow>
    @Query("DELETE FROM activity_day WHERE scope=:scope") suspend fun reset(scope: String)
    @Upsert suspend fun save(feed: FeedState)
    @Upsert suspend fun save(day: DownloadedDay)
    @Upsert suspend fun save(base: BookingBase)
    @Insert suspend fun insert(attempt: BookingAttempt)
    @Update suspend fun update(attempt: BookingAttempt)
}

internal val activityMigration = object : Migration(17, 18) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("CREATE TABLE activity_feed (scope TEXT PRIMARY KEY NOT NULL, cursor TEXT NOT NULL)")
        db.execSQL("""CREATE TABLE activity_day (scope TEXT NOT NULL, date TEXT NOT NULL,
            payload TEXT NOT NULL, PRIMARY KEY(scope,date))""")
        db.execSQL("""CREATE TABLE activity_base (scope TEXT NOT NULL, uuid TEXT NOT NULL,
            date TEXT NOT NULL, revision INTEGER NOT NULL, agreed TEXT, issue TEXT, PRIMARY KEY(scope,uuid))""")
        db.execSQL("""CREATE TABLE activity_attempt (operation TEXT PRIMARY KEY NOT NULL,
            scope TEXT NOT NULL, envelope TEXT NOT NULL, parts TEXT NOT NULL, outcome TEXT)""")
    }
}
