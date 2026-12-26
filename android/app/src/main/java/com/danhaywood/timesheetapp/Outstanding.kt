package com.danhaywood.timesheetapp

import androidx.room.withTransaction
import kotlinx.coroutines.flow.combine
import org.json.JSONObject

internal data class Outstanding(val row: PendingRow, val parts: Map<String,String?>) {
    val blocked get() = parts.values.any { it != null }
    fun value(key: String): JSONObject {
        val edit = row.edit()
        return JSONObject(edit.after[key] ?: edit.before.getValue(key))
    }

    fun label(key: String): String {
        val json = value(key)
        val prefix = if (key in row.edit().after) "" else "Delete · "
        val values = if (key.startsWith("entry/")) listOf(json.getString("date"),
            json.getString("projectCode"),time(json.getInt("start")) + "–" + time(json.getInt("end")),
            json.optString("description"),json.optString("ticketNumbers"))
        else listOf(key.replaceFirst("/", " ")) + json.keys().asSequence()
            .filter { it !in setOf("base","clientId","code","number") && !json.isNull(it) }
            .map { "$it = ${json.get(it)}" }.toList()
        return prefix + values.filter { it !in setOf("null","","[]") }.joinToString(" · ")
    }
}

internal data class Dashboard(val state: SyncState = SyncState(), val saves: List<Outstanding> = emptyList(),
    val discrepancies: Map<String,String> = emptyMap(),
    val activityIssues: Map<String,String> = emptyMap()) {
    val blocked = saves.count { it.blocked }
}

internal suspend fun TimesheetDatabase.dashboard() = withTransaction {
    val state = syncState()
    val reasons = state.held()
    val done = sync().resolved().mapTo(mutableSetOf()) { it.logical to it.record }
    val saves = pending().all().map { row ->
        val keys = row.edit().targets.filter { (row.operation to it) !in done }
        Outstanding(row,keys.associateWith { reasons[it] })
    }
    val exceptions = association().evidence().mapNotNull { e -> e.reason?.let { e.record to it } }.toMap()
    val other = (exceptions + reasons) - saves.flatMap { it.parts.keys }.toSet()
    Dashboard(state,saves,other.filterKeys { !it.startsWith("entry/") },
        other.filterKeys { it.startsWith("entry/") })
}

internal fun TimesheetDatabase.watchDashboard() =
    combine(status().observe(),status().queue(),status().resolutions(),status().exceptions()) { _,_,_,_ ->
        dashboard()
    }
