package com.danhaywood.timesheetapp

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

internal fun Modifier.bookingColumn(lane: BookingLane, local: Boolean) = layout { measurable, constraints ->
    val width = constraints.maxWidth
    val strip = if (local) 10.dp.roundToPx() else null
    val left = lane.edge(lane.index, width, strip)
    val size = lane.edge(lane.index + 1, width, strip) - left
    val card = measurable.measure(constraints.copy(minWidth = size, maxWidth = size))
    layout(width, card.height) { card.place(left, 0) }
}

@Composable
internal fun OverlapButton(gestures: TimelineGestures, screen: WorkingTimeline?) {
    val preview = screen?.connection?.preview
    val server = preview?.server == true
    val entries = if (server) preview.cached?.activities(screen.date).orEmpty() else emptyList()
    val lanes = if (server) bookingLanes(entries.mapNotNull { it.row.booking() }) else gestures.lanes
    val affected = lanes.filterValues { it.overlaps }.keys
    if (affected.isEmpty()) return
    var open by remember(affected, server) { mutableStateOf(false) }
    val label = "Overlapping activities (${affected.size})"
    HeaderHint(label) {
        IconButton(onClick = { open = true }, enabled = server || gestures.editable,
            modifier = Modifier.semantics { contentDescription = label }) {
            Text("⚠", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.titleLarge)
        }
    }
    if (!open) return
    if (server) {
        ActivityDetails(entries.filter { it.row.id in affected }
            .sortedWith(compareBy({ it.row.start }, { it.row.id }))) { open = false }
        return
    }
    val day = gestures.day
    val visible = day.entries.associateBy { it.id.toString() }
    val protected = day.context.hidden.associateBy { it.id }
    val projects = day.projects.associateBy { it.id.toString() }
    ChoiceDialog(label, { open = false }) {
        affected.forEachIndexed { i, id ->
            val entry = visible[id]
            val row = protected[id]
            val booking = entry?.booking() ?: row?.booking() ?: return@forEachIndexed
            val project = entry?.project ?: projects[row?.projectId]
            val title = listOf("${i+1}. ${project?.code}", TimeRange(booking.start,booking.end).label,
                booking.origin.name, entry?.description ?: row?.description.orEmpty()).filter { it.isNotBlank() }
                .joinToString(" · ")
            if (entry == null) Text("$title · Off grid", Modifier.padding(12.dp))
            else TextButton(onClick = { open = false; gestures.edit(entry) },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text(title) }
        }
    }
}

@Composable
internal fun BoundaryChoices(gestures: TimelineGestures) {
    fun close() { gestures.boundaryOptions = emptyList() }
    ChoiceDialog("Choose a shared boundary", ::close) {
        gestures.boundaryOptions.forEachIndexed { i, pair ->
            fun describe(item: Allocation) = "${item.project.code} ${item.timeRange} · ${item.origin}"
            TextButton(onClick = {
                gestures.chosenBoundary = pair
                close()
            }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Text("${i+1}. ${describe(pair.before)} → ${describe(pair.after)}")
            }
        }
    }
}

@Composable
internal fun ChoiceDialog(title: String, close: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    AlertDialog(onDismissRequest = close, title = { Text(title) },
        text = { Column(Modifier.verticalScroll(rememberScrollState()), content = content) },
        confirmButton = { TextButton(onClick = close) { Text("Cancel") } })
}
