package com.danhaywood.timesheetapp

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import java.text.DateFormat
import java.util.Date
import org.json.JSONArray

private fun stamp(value: Long?) = value?.let { DateFormat.getDateTimeInstance().format(Date(it)) } ?: "No successful sync"
private fun grant(value: Boolean?) = when (value) {
    true -> "Can write"
    false -> "Read only"
    null -> "Permission unknown"
}

@Composable
private fun Section(label: String, count: Int, body: @Composable () -> Unit) {
    if (count == 0) return
    var open by rememberSaveable { mutableStateOf(false) }
    TextButton(onClick = { open = !open }) { Text("$label ($count)") }
    if (open) Column { body() }
}

@Composable
internal fun SyncDashboard(data: Dashboard, open: (Outstanding?,String) -> Unit) {
    val state = data.state
    Text("Last complete sync · " + stamp(state.completeAt))
    Text("Catalogue · " + grant(state.catalogueWrites))
    Text(stamp(state.catalogueAt))
    Text("Activities · " + grant(state.activityWrites))
    Text(stamp(state.activitiesAt))
    state.failure?.let { Text(it) }
    state.retryAt?.let { Text("Retry from " + stamp(it)) }
    Text("${data.saves.size} pending · ${data.blocked} blocked")
    for (blocked in listOf(true,false)) {
        val group = data.saves.filter { it.blocked == blocked }
        Section(if (blocked) "Blocked" else "Waiting",group.size) {
            for (item in group) {
                HorizontalDivider()
                for ((key,reason) in item.parts) {
                    Text(item.label(key))
                    Text(reason ?: "Waiting for sync")
                    if (key in item.row.edit().after) TextButton(onClick = { open(item,key) }) {
                        Text("Review " + key.substringBefore('/').replace("entry","booking"))
                    }
                }
            }
        }
    }
    Section("Catalogue discrepancies",data.discrepancies.size) {
        for ((key,reason) in data.discrepancies) {
            Text(key.replaceFirst("/"," ") + " · " + reason)
            if (key.startsWith("project/")) TextButton(onClick = { open(null,key) }) { Text("Review project") }
        }
    }
    Section("Activity issues",data.activityIssues.size) {
        for ((key,reason) in data.activityIssues) Text(key.substringAfter('/') + " · " + reason)
    }
    val warnings = remember(state.warnings) { JSONArray(state.warnings) }
    Section("Reporting warnings",warnings.length()) {
        for (i in 0 until warnings.length()) Text(warnings.getString(i))
    }
}
