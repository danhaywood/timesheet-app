package com.danhaywood.timesheetapp

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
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
import java.time.format.DateTimeFormatter

@Composable
internal fun SourceSelector(screen: WorkingTimeline, enabled: Boolean) {
    val connection = screen.connection ?: return
    val preview = connection.preview
    var configure by rememberSaveable { mutableStateOf(false) }
    if (configure) ConnectionDialog(connection) { configure = false }
    SingleChoiceSegmentedButtonRow(Modifier.widthIn(max = 200.dp)) {
        for ((index, label) in listOf("Local", "Server").withIndex()) {
            val server = index == 1
            SegmentedButton(
                selected = preview.server == server,
                shape = SegmentedButtonDefaults.itemShape(index, 2),
                enabled = !server || (enabled && !connection.updating && !connection.checking),
                modifier = Modifier.heightIn(min = 48.dp),
                onClick = {
                    if (!server) preview.local()
                    else if (!connection.bound) configure = true
                    else preview.show(screen.date)
                },
                label = { Text(label) }
            )
        }
    }
}

@Composable
internal fun ServerBar(screen: WorkingTimeline, preview: WeekPreview) {
    val cached = preview.cached
    val other = remember(cached, screen.date) {
        cached?.activities(screen.date)?.filterNot { it.onGrid }.orEmpty()
    }
    var listOpen by remember(cached, screen.date) { mutableStateOf(false) }
    if (listOpen) ActivityDetails(other) { listOpen = false }
    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
        itemVerticalAlignment = Alignment.CenterVertically) {
        SourceSelector(screen, true)
        Text("Read-only", style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary)
        if (other.isNotEmpty()) {
            TextButton(onClick = { listOpen = true }) { Text("Off grid (${other.size})") }
        }
    }
    val status = when {
        cached == null -> if (preview.failure == null) "Loading server week…" else "Server week unavailable"
        else -> {
            val fetched = cached.fetched.format(DateTimeFormatter.ofPattern("d MMM HH:mm"))
            val empty = if (cached.activities(screen.date).isEmpty()) " · No activities" else ""
            "${cached.week.owner.name} · Fetched $fetched$empty"
        }
    }
    Text(status, Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        style = MaterialTheme.typography.labelMedium)
}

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
    val scheduled = remember(entries) { entries.filter { it.onGrid }.sortedBy { it.row.start } }
    var selection by remember(entries) { mutableStateOf(emptyList<ServerActivity>()) }
    if (selection.isNotEmpty()) ActivityDetails(selection) { selection = emptyList() }
    val density = LocalDensity.current
    Box(Modifier.fillMaxSize().pointerInput(axis, scheduled) {
        detectTapGestures(onTap = { point ->
            val radius = if (axis.slotPx < 24.dp.toPx()) 24.dp.toPx() else 0f
            selection = scheduled.filter {
                axis.y(it.row.start) <= point.y + radius && axis.y(it.row.end) > point.y - radius
            }
        })
    }) {
        for (activity in scheduled) {
            val row = activity.row
            val top = axis.y(row.start)
            val height = with(density) { (axis.y(row.end) - top).toDp() }
            val ink = Color(activity.project.argb)
            val colors = MaterialTheme.colorScheme
            Row(Modifier.offset { IntOffset(0, top) }.fillMaxWidth().height(height)
                .clearAndSetSemantics {
                    contentDescription = listOf(activity.title, row.description, activity.tickets)
                        .filter(String::isNotBlank).joinToString(", ")
                    onClick("Inspect activity") { selection = listOf(activity); true }
                }.padding(vertical = 1.dp).background(lerp(colors.surface, ink, 0.18f), MaterialTheme.shapes.small)) {
                Spacer(Modifier.width(4.dp).fillMaxHeight().background(ink))
                if (height >= with(density) { 18.sp.toDp() }) {
                    Column(Modifier.padding(horizontal = 8.dp)) {
                        Text(activity.title, style = MaterialTheme.typography.labelLarge,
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
private fun ActivityDetails(choices: List<ServerActivity>, close: () -> Unit) {
    var selected by remember(choices) { mutableStateOf(choices.singleOrNull()) }
    val activity = selected
    AlertDialog(
        onDismissRequest = close,
        title = { Text(if (activity == null) "Choose an activity" else "Server activity · Read-only") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (activity == null) {
                    choices.forEach { item ->
                        TextButton(onClick = { selected = item }) { Text(item.title) }
                    }
                } else {
                    Text(activity.title, style = MaterialTheme.typography.titleMedium)
                    Text(activity.row.description.ifBlank { "No notes" })
                    Text(if (activity.tickets.isEmpty()) "No tickets" else "Tickets · ${activity.tickets}")
                }
            }
        },
        confirmButton = { TextButton(onClick = close) { Text("Close") } }
    )
}
