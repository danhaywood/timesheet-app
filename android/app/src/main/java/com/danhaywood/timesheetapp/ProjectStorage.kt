package com.danhaywood.timesheetapp

import androidx.room.*
import java.util.UUID

@Entity(tableName = "projects", indices = [Index("code", unique = true), Index("clientId")],
    foreignKeys = [ForeignKey(ClientRow::class, ["id"], ["clientId"])])
internal data class ProjectRow(
    @PrimaryKey val id: String,
    val name: String,
    val argb: Int,
    val position: Int,
    @ColumnInfo(defaultValue = "1") val active: Boolean,
    @ColumnInfo(defaultValue = "''") val nameKey: String,
    val clientId: String?,
    val description: String? = null,
    val code: String = name.businessCode()
)

@Entity(
    tableName = "project_aliases",
    primaryKeys = ["projectId", "aliasKey"],
    foreignKeys = [ForeignKey(ProjectRow::class, ["id"], ["projectId"])]
)
internal data class AliasRow(val projectId: String, val aliasKey: String, val alias: String, val position: Int)

@Dao
internal interface ProjectDao {
    @Query("SELECT code FROM retired_clients")
    suspend fun reservedCodes(): List<String>
    @Query("DELETE FROM project_aliases WHERE projectId = :project")
    suspend fun clearAliases(project: String)

    @Insert suspend fun reserve(client: RetiredClient)
    @Query("SELECT EXISTS(SELECT 1 FROM retired_clients WHERE code = :code)")
    suspend fun isReserved(code: String): Boolean
    @Query("SELECT * FROM clients ORDER BY nameKey")
    suspend fun clients(): List<ClientRow>

    @Insert suspend fun insert(row: ClientRow)
    @Update suspend fun update(row: ClientRow)
    @Query("DELETE FROM clients WHERE id = :id AND NOT EXISTS (SELECT 1 FROM projects WHERE clientId = :id) AND NOT EXISTS (SELECT 1 FROM tickets WHERE clientId = :id)")
    suspend fun deleteUnused(id: String): Int

    @Query("SELECT * FROM projects ORDER BY position")
    suspend fun projects(): List<ProjectRow>

    @Query("SELECT * FROM project_aliases ORDER BY position")
    suspend fun aliases(): List<AliasRow>

    @Insert suspend fun insert(row: ProjectRow)
    @Insert suspend fun insert(row: AliasRow)
    @Update suspend fun update(row: ProjectRow)

}

// Read the catalogue inside the caller's transaction.
internal suspend fun ProjectDao.catalogue(rows: List<ProjectRow>, clients: List<Client>): List<Project> {
    val byId = clients.associateBy { it.id.toString() }
    val aliases = aliases().groupBy({ it.projectId }, { it.alias })
    return rows.map {
        Project(UUID.fromString(it.id), it.name, it.argb, it.active, aliases[it.id].orEmpty(), it.clientId?.let(byId::getValue), it.description, it.code)
    }
}

internal class ProjectConflict : Exception()

internal suspend fun ProjectDao.write(before: Project?, draft: Project): PendingEdit? {
    val rows = projects()
    val clients = clients().map { it.client() }
    val projects = catalogue(rows, clients)
    val next = draft.normalised(before)
    val client = requireNotNull(next.client)
    require(client in clients)
    val current = projects.find { it.id == next.id }
    if (current == next) return null
    if (current != before || (before != null && before.id != next.id)) throw ProjectConflict()
    require(next.problem(projects) == null)
    require(next.aliases == before?.aliases.orEmpty())
    val id = next.id.toString()
    val position = rows.find { it.id == id }?.position ?: ((rows.lastOrNull()?.position ?: -1) + 1)
    val row = ProjectRow(id, next.name, next.argb, position, next.active, next.name.nameKey(), client.id.toString(), next.description, next.code)
    if (before == null) insert(row) else update(row)
    return PendingEdit(before?.snapshot(position).orEmpty(), next.snapshot(position))

}
