package com.danhaywood.timesheetapp

import androidx.room.*
import java.util.UUID

@Entity(tableName = "clients", indices = [Index("nameKey", unique = true), Index("code", unique = true)])
internal data class ClientRow(
    @PrimaryKey val id: String,
    val name: String,
    val nameKey: String,
    val included: Boolean,
    val ticketPrefix: String?,
    val ticketPolicy: String? = null,
    val code: String = name.businessCode()
) {
    fun client() = Client(UUID.fromString(id), name, included, ticketPrefix, ticketPolicy, code)
}

@Entity(tableName = "retired_clients")
internal data class RetiredClient(@PrimaryKey val code: String)

internal suspend fun ProjectDao.writeClient(before: Client?, draft: Client): PendingEdit? {
    val next = draft.normalised()
    val all = clients().map { it.client() }
    val current = all.find { it.id == next.id }
    if (current == next) return null
    require(current == before && (before == null || before.id == next.id))
    require(!isReserved(next.code))
    require(next.problem(all) == null)
    val row = ClientRow(next.id.toString(), next.name, next.name.nameKey(), next.included, next.ticketPrefix, next.ticketPolicy, next.code)
    if (before == null) insert(row) else update(row)
    return PendingEdit(before?.snapshot().orEmpty(), next.snapshot())
}
