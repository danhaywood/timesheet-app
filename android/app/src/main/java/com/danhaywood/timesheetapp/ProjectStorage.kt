package com.danhaywood.timesheetapp

import androidx.room.*
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import java.util.UUID

@Entity(tableName = "projects", indices = [Index("nameKey", unique = true)])
internal data class ProjectRow(
    @PrimaryKey val id: String,
    val name: String,
    val argb: Int,
    val position: Int,
    @ColumnInfo(defaultValue = "1") val active: Boolean,
    @ColumnInfo(defaultValue = "''") val nameKey: String,
    val client: String?
)

@Entity(
    tableName = "project_aliases",
    primaryKeys = ["projectId", "aliasKey"],
    foreignKeys = [ForeignKey(ProjectRow::class, ["id"], ["projectId"])]
)
internal data class AliasRow(val projectId: String, val aliasKey: String, val alias: String, val position: Int)

internal val projectMigration = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE projects ADD COLUMN active INTEGER NOT NULL DEFAULT 1")
        db.execSQL("ALTER TABLE projects ADD COLUMN nameKey TEXT NOT NULL DEFAULT ''")
        db.query("SELECT id, name FROM projects").use { rows ->
            while (rows.moveToNext()) {
                db.execSQL("UPDATE projects SET nameKey = ? WHERE id = ?",
                    arrayOf(rows.getString(1).nameKey(), rows.getString(0)))
            }
        }
        db.execSQL("CREATE UNIQUE INDEX index_projects_nameKey ON projects(nameKey)")
        db.execSQL("""
            CREATE TABLE project_aliases (
                projectId TEXT NOT NULL, aliasKey TEXT NOT NULL, alias TEXT NOT NULL, position INTEGER NOT NULL,
                PRIMARY KEY(projectId, aliasKey), FOREIGN KEY(projectId) REFERENCES projects(id)
            )
        """.trimIndent())
    }
}

internal val clientMigration = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE projects ADD COLUMN client TEXT")
    }
}

@Dao
internal interface ProjectDao {
    @Query("SELECT * FROM projects ORDER BY position")
    suspend fun projects(): List<ProjectRow>

    @Query("SELECT * FROM project_aliases ORDER BY position")
    suspend fun aliases(): List<AliasRow>

    @Insert suspend fun insert(row: ProjectRow)
    @Update suspend fun update(row: ProjectRow)
    @Query("DELETE FROM project_aliases WHERE projectId = :id")
    suspend fun clearAliases(id: String)
    @Insert suspend fun insertAliases(rows: List<AliasRow>)
}

// Read both tables inside the caller's transaction.
internal suspend fun ProjectDao.catalogue(rows: List<ProjectRow>): List<Project> {
    val aliases = aliases().groupBy({ it.projectId }, { it.alias })
    return rows.map {
        Project(UUID.fromString(it.id), it.name, it.argb, it.active, aliases[it.id].orEmpty(), it.client)
    }
}

internal class ProjectConflict : Exception()

internal suspend fun ProjectDao.write(before: Project?, draft: Project) {
    val rows = projects()
    val projects = catalogue(rows)
    val next = draft.normalised(projects)
    val current = projects.find { it.id == next.id }
    if (current == next) return
    if (current != before || (before != null && before.id != next.id)) throw ProjectConflict()
    require(next.problem(projects) == null)
    val id = next.id.toString()
    val position = rows.find { it.id == id }?.position ?: ((rows.lastOrNull()?.position ?: -1) + 1)
    val row = ProjectRow(id, next.name, next.argb, position, next.active, next.name.nameKey(), next.client)
    if (before == null) insert(row) else update(row)
    clearAliases(id)
    insertAliases(next.aliases.mapIndexed { index, alias -> AliasRow(id, alias.nameKey(), alias, index) })
}
