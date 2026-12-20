package com.danhaywood.timesheetapp

import android.content.Context
import androidx.room.*
import androidx.sqlite.db.SupportSQLiteDatabase
import java.time.LocalDate
import java.time.YearMonth
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Entity(
    tableName = "allocations",
    foreignKeys = [ForeignKey(ProjectRow::class, ["id"], ["projectId"])],
    indices = [Index("date", "start"), Index("projectId")]
)
internal data class AllocationRow(
    @PrimaryKey val id: String,
    val projectId: String,
    val date: String,
    val start: Int,
    val end: Int,
    val description: String
)

@Dao
internal interface TimesheetDao {
    @Query("SELECT * FROM allocations WHERE date = :date ORDER BY start")
    suspend fun entries(date: String): List<AllocationRow>

    @Query("""
        SELECT p.id, p.name, p.client, p.active, p.argb, SUM(a.`end` - a.start) AS minutes
        FROM allocations a JOIN projects p ON p.id = a.projectId
        WHERE a.date >= :first AND a.date < :until
        GROUP BY p.id ORDER BY p.position
    """)
    fun totals(first: String, until: String): Flow<List<ProjectMinutes>>

    @Insert suspend fun insert(row: AllocationRow)
    @Update suspend fun update(row: AllocationRow)
    @Query("DELETE FROM allocations WHERE date = :date AND id = :id")
    suspend fun delete(date: String, id: String)
}

@Database(entities = [ProjectRow::class, AliasRow::class, AllocationRow::class], version = 3, exportSchema = true)
internal abstract class TimesheetDatabase : RoomDatabase() {
    abstract fun projects(): ProjectDao
    abstract fun timesheet(): TimesheetDao

    companion object {
        fun open(context: Context, name: String): TimesheetDatabase =
            Room.databaseBuilder(context.applicationContext, TimesheetDatabase::class.java, name)
                .addMigrations(projectMigration, clientMigration)
                .addCallback(object : Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        Project.entries.forEachIndexed { index, project ->
                            db.execSQL(
                                "INSERT INTO projects(id, name, argb, position, nameKey) VALUES (?, ?, ?, ?, ?)",
                                arrayOf<Any>(project.id.toString(), project.name, project.argb, index, project.name.nameKey())
                            )
                        }
                    }
                }).build()
    }
}

internal data class DaySnapshot(
    val date: LocalDate,
    val projects: List<Project>,
    val entries: List<Allocation>
)

internal interface DayStore {
    fun observe(date: LocalDate): Flow<DaySnapshot>
    suspend fun save(before: DaySnapshot, next: List<Allocation>)
    suspend fun restore(before: DaySnapshot, previous: List<Allocation>) = save(before, previous)
}

internal class RoomDayStore(private val db: TimesheetDatabase) : DayStore, ProjectStore, MonthlyStore {
    private val dao = db.timesheet()

    override suspend fun saveProject(before: Project?, next: Project) {
        db.withTransaction { db.projects().write(before, next) }
    }

    override fun totals(month: YearMonth) =
        dao.totals(month.atDay(1).toString(), month.plusMonths(1).atDay(1).toString())

    override fun observe(date: LocalDate) =
        db.invalidationTracker.createFlow("projects", "project_aliases", "allocations").map {
            db.withTransaction { read(date) }
        }

    private suspend fun read(date: LocalDate): DaySnapshot {
        val projects = db.projects().run { catalogue(projects()) }
        val byId = projects.associateBy { it.id.toString() }
        check(projects.isNotEmpty())
        val entries = dao.entries(date.toString()).map {
            Allocation(byId.getValue(it.projectId), it.start, it.end, it.description, UUID.fromString(it.id))
        }
        check(validationProblem(entries) == null)
        return DaySnapshot(date, projects, entries)
    }

    override suspend fun save(before: DaySnapshot, next: List<Allocation>) =
        writeDay(before, next, restoring = false)

    // Only TimelineDay.undo supplies a retained, previously committed snapshot.
    override suspend fun restore(before: DaySnapshot, previous: List<Allocation>) =
        writeDay(before, previous, restoring = true)

    private suspend fun writeDay(before: DaySnapshot, next: List<Allocation>, restoring: Boolean) {
        db.withTransaction {
            val current = read(before.date)
            // A retry can follow a successful transaction whose acknowledgement was lost.
            if (current == before.copy(entries = next)) return@withTransaction
            check(current == before) { "Day has changed" }
            require(validationProblem(next) == null && next.all { it.project in current.projects })
            val date = before.date.toString()
            val original = current.entries.associateBy { it.id }
            require(restoring || next.all { it.project.active || original[it.id]?.project?.id == it.project.id })
            val retained = next.map { it.id }.toSet()
            for (id in original.keys - retained) dao.delete(date, id.toString())
            for (entry in next) {
                val old = original[entry.id]
                if (old == entry) continue
                val row = AllocationRow(entry.id.toString(), entry.project.id.toString(), date,
                    entry.start, entry.end, entry.description)
                if (old == null) dao.insert(row) else dao.update(row)
            }
        }
    }
}
