package com.danhaywood.timesheetapp

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import java.time.LocalDate

@Composable
internal fun PreviewStatus(preview: WeekPreview, date: LocalDate) {
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        val failure = preview.failure
        if (failure == null) CircularProgressIndicator()
        else {
            Text(failure.message)
            Button(onClick = { preview.show(date, refresh = true) }) { Text("Retry") }
        }
    }
}

@Composable
internal fun ServerCards(axis: TimeAxis, entries: List<ServerActivity>) {
    val scheduled = remember(entries) {
        entries.filter { it.onGrid }.sortedWith(compareBy({ it.row.start }, { it.row.id }))
    }
    val lanes = remember(entries) { bookingLanes(entries.mapNotNull { it.row.booking() }) }
    var selection by remember(entries) { mutableStateOf(emptyList<ServerActivity>()) }
    if (selection.isNotEmpty()) ActivityDetails(selection) { selection = emptyList() }
    val density = LocalDensity.current
    Box(Modifier.fillMaxSize().pointerInput(axis, scheduled) {
        detectTapGestures(onTap = { point ->
            val radius = if (axis.slotPx < 24.dp.toPx()) 24.dp.toPx() else 0f
            selection = scheduled.filter {
                val lane = lanes.getValue(it.row.id)
                if (lane.overlaps) lane.hit(point.x, point.y, size.width, null,
                    axis.y(it.row.start), axis.y(it.row.end), 48.dp.toPx())
                else axis.y(it.row.start) <= point.y + radius && axis.y(it.row.end) > point.y - radius
            }
        })
    }) {
        for (activity in scheduled) {
            val row = activity.row
            val lane = lanes.getValue(row.id)
            val top = axis.y(row.start)
            val height = with(density) { (axis.y(row.end) - top).toDp() }
            val ink = Color(activity.project.argb)
            val colors = MaterialTheme.colorScheme
            Row(Modifier.offset { IntOffset(0, top) }.bookingColumn(lane, local = false).fillMaxWidth().height(height)
                .clearAndSetSemantics {
                    contentDescription = listOf(activity.title, row.description, activity.tickets,
                        if (lane.overlaps) "Overlap, ${row.origin}" else "")
                        .filter(String::isNotBlank).joinToString(", ")
                    onClick("Inspect activity") { selection = listOf(activity); true }
                }.padding(vertical = 1.dp).background(lerp(colors.surface, ink, 0.18f), MaterialTheme.shapes.small)) {
                Spacer(Modifier.width(4.dp).fillMaxHeight().background(ink))
                if (height >= with(density) { 18.sp.toDp() }) {
                    Column(Modifier.padding(horizontal = 8.dp)) {
                        Text((if (lane.overlaps) "⚠ " else "") + activity.title, style = MaterialTheme.typography.labelLarge,
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(row.description, style = MaterialTheme.typography.bodySmall,
                            maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

@Composable
internal fun ActivityDetails(choices: List<ServerActivity>, close: () -> Unit) {
    var selected by remember(choices) { mutableStateOf(choices.singleOrNull()) }
    val activity = selected
    AlertDialog(
        onDismissRequest = close,
        title = { Text(if (activity == null) "Choose an activity" else "Server activity · Read-only") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (activity == null) {
                    choices.forEachIndexed { i, item ->
                        TextButton(onClick = { selected = item }) { Text("${i+1}. ${item.title} · ${item.row.origin}") }
                    }
                } else {
                    Text(activity.title, style = MaterialTheme.typography.titleMedium)
                    Text("Origin · ${activity.row.origin}")
                    Text(activity.row.description.ifBlank { "No notes" })
                    Text(if (activity.tickets.isEmpty()) "No tickets" else "Tickets · ${activity.tickets}")
                }
            }
        },
        confirmButton = { TextButton(onClick = close) { Text("Close") } }
    )
}
