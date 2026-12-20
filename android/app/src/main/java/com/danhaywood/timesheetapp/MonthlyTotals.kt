package com.danhaywood.timesheetapp

import java.time.YearMonth
import kotlinx.coroutines.flow.Flow

internal interface MonthlyStore {
    fun totals(month: YearMonth): Flow<List<ProjectMinutes>>
}

internal data class ProjectMinutes(
    val id: String,
    val name: String,
    val client: String?,
    val active: Boolean,
    val argb: Int,
    val minutes: Int,
    val clientId: String?,
    val included: Boolean?
)

internal data class ClientMinutes(val name: String, val projects: List<ProjectMinutes>) {
    val minutes = projects.sumOf { it.minutes }
}

/** Rows arrive in catalogue order and include all inactive and unassigned work. */
internal class MonthlyTotals(val projects: List<ProjectMinutes>) {
    val clients = projects.filter { it.included == true }
        .groupBy { checkNotNull(it.clientId) }
        .values.map { rows -> ClientMinutes(checkNotNull(rows.first().client), rows) }
        .sortedBy { it.name.nameKey() }
    val omissions = when {
        projects.any { it.included == false } && projects.any { it.clientId == null } ->
            "Excluded clients and projects without a client are omitted."
        projects.any { it.included == false } -> "Some clients are excluded in Clients."
        projects.any { it.clientId == null } -> "Projects without a client are excluded."
        else -> null
    }
    val recordedMinutes = projects.sumOf { it.minutes }
    val clientMinutes = clients.sumOf { it.minutes }
}

internal fun durationLabel(minutes: Int): String {
    val hours = minutes / 60
    val rest = minutes % 60
    return when {
        hours == 0 -> "${rest}m"
        rest == 0 -> "${hours}h"
        else -> "${hours}h ${rest}m"
    }
}
