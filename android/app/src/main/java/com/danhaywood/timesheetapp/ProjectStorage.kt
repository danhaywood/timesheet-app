package com.danhaywood.timesheetapp

import androidx.room.*
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import java.util.UUID

@Entity(tableName = "projects", indices = [Index("nameKey", unique = true), Index("clientId")],
    foreignKeys = [ForeignKey(ClientRow::class, ["id"], ["clientId"])])
internal data class ProjectRow(
    @PrimaryKey val id: String,
    val name: String,
    val argb: Int,
    val position: Int,
    @ColumnInfo(defaultValue = "1") val active: Boolean,
    @ColumnInfo(defaultValue = "''") val nameKey: String,
    val clientId: String?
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
    @Query("SELECT * FROM clients ORDER BY nameKey")
    suspend fun clients(): List<ClientRow>

    @Insert suspend fun insert(row: ClientRow)
    @Update suspend fun update(row: ClientRow)
    @Query("DELETE FROM clients WHERE id = :id AND NOT EXISTS (SELECT 1 FROM projects WHERE clientId = :id) AND NOT EXISTS (SELECT 1 FROM tickets WHERE clientId = :id)")
    suspend fun deleteUnused(id: String): Int

    @Query("""SELECT EXISTS(SELECT 1 FROM allocations a JOIN activity_tickets l ON a.id = l.allocationId
        WHERE a.projectId = :projectId)""")
    suspend fun hasTickets(projectId: String): Boolean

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

// Read the catalogue inside the caller's transaction.
internal suspend fun ProjectDao.catalogue(rows: List<ProjectRow>, clients: List<Client>): List<Project> {
    val byId = clients.associateBy { it.id.toString() }
    val aliases = aliases().groupBy({ it.projectId }, { it.alias })
    return rows.map {
        Project(UUID.fromString(it.id), it.name, it.argb, it.active, aliases[it.id].orEmpty(), it.clientId?.let(byId::getValue))
    }
}

internal class ProjectConflict : Exception()

internal suspend fun ProjectDao.write(before: Project?, draft: Project) {
    val rows = projects()
    val clients = clients().map { it.client() }
    val projects = catalogue(rows, clients)
    val next = draft.normalised()
    val client = requireNotNull(next.client)
    require(client in clients)
    val current = projects.find { it.id == next.id }
    if (current == next) return
    if (current != before || (before != null && before.id != next.id)) throw ProjectConflict()
    require(next.problem(projects) == null)
    val id = next.id.toString()
    if (current?.client?.id != client.id) require(!hasTickets(id))
    val position = rows.find { it.id == id }?.position ?: ((rows.lastOrNull()?.position ?: -1) + 1)
    val row = ProjectRow(id, next.name, next.argb, position, next.active, next.name.nameKey(), client.id.toString())
    if (before == null) insert(row) else update(row)
    clearAliases(id)
    insertAliases(next.aliases.mapIndexed { index, alias -> AliasRow(id, alias.nameKey(), alias, index) })
}
