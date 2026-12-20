package com.danhaywood.timesheetapp

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.CancellationException

private val monthFormat = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.UK)

@Composable
internal fun TotalsDialog(report: MonthlyReport, close: () -> Unit) {
    Dialog(onDismissRequest = close, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize()) {
            Column(Modifier.safeDrawingPadding().padding(horizontal = 20.dp)) {
                Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Totals", Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                    TextButton(onClick = close) { Text("Close") }
                }
                val month = report.month
                var attempt by remember(month) { mutableIntStateOf(0) }
                // Replacing this subtree clears the previous result before a new query can emit.
                key(month, attempt) {
                    ReportPeriod(report, month) { attempt++ }
                }
            }
        }
    }
}

@Composable
private fun ReportPeriod(report: MonthlyReport, month: YearMonth, retry: () -> Unit) {
    var totals by remember { mutableStateOf<MonthlyTotals?>(null) }
    var failed by remember { mutableStateOf(false) }
    LaunchedEffect(report, month) {
        try {
            report.store.totals(month).collect { totals = MonthlyTotals(it) }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            failed = true
        }
    }
    val data = totals
    val byClient = report.byClient
    LazyColumn(Modifier.fillMaxWidth(), contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            Text(month.format(monthFormat), Modifier.semantics { heading() },
                style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton(onClick = report::previousMonth, modifier = Modifier.weight(1f)) { Text("Previous month") }
                TextButton(onClick = report::currentMonth, modifier = Modifier.weight(1f)) { Text("Current month") }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (client in listOf(true, false)) {
                    FilterChip(
                        selected = byClient == client,
                        onClick = { report.byClient = client },
                        modifier = Modifier.weight(1f),
                        label = { Text(if (client) "By client" else "By project") }
                    )
                }
            }
        }
        when {
            failed -> item {
                Text("Couldn’t load totals", color = MaterialTheme.colorScheme.error)
                OutlinedButton(onClick = retry) { Text("Retry") }
            }
            data == null -> item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
            else -> {
                item {
                    val label = if (byClient) "Client total" else "Recorded time"
                    val minutes = if (byClient) data.clientMinutes else data.recordedMinutes
                    Surface(Modifier.fillMaxWidth().padding(vertical = 12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer, shape = MaterialTheme.shapes.large) {
                        Column(Modifier.padding(18.dp).semantics(mergeDescendants = true) {}) {
                            Text(label, style = MaterialTheme.typography.labelLarge)
                            DurationText(minutes, prominent = true)
                        }
                    }
                    when {
                        data.projects.isEmpty() -> Text("No time recorded this month.")
                        byClient && data.clients.isEmpty() ->
                            Text("No clients assigned. Choose By project to see recorded time, or set Client in Projects.")
                        byClient -> Text("Projects without a client are excluded.",
                            style = MaterialTheme.typography.bodySmall)
                    }
                }
                if (byClient) {
                    for (client in data.clients) {
                        item {
                            Row(Modifier.fillMaxWidth().padding(top = 20.dp, bottom = 8.dp)
                                .semantics(mergeDescendants = true) { heading() },
                                verticalAlignment = Alignment.CenterVertically) {
                                Text(client.name, Modifier.weight(1f).padding(end = 12.dp),
                                    style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                DurationText(client.minutes)
                            }
                        }
                        items(client.projects, key = { it.id }) { ProjectDuration(it) }
                    }
                } else {
                    items(data.projects, key = { it.id }) { ProjectDuration(it, showClient = true) }
                }
            }
        }
    }
}

@Composable
private fun ProjectDuration(project: ProjectMinutes, showClient: Boolean = false) {
    Row(Modifier.fillMaxWidth().heightIn(min = 52.dp).padding(vertical = 8.dp)
        .semantics(mergeDescendants = true) {}, verticalAlignment = Alignment.CenterVertically) {
        Spacer(Modifier.size(12.dp).background(Color(project.argb), CircleShape))
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(project.name, style = MaterialTheme.typography.bodyLarge)
            val detail = listOfNotNull(
                if (showClient) project.client ?: "No client" else null,
                if (!project.active) "Inactive" else null
            )
            if (detail.isNotEmpty()) Text(detail.joinToString(" · "), style = MaterialTheme.typography.bodySmall)
        }
        DurationText(project.minutes)
    }
    HorizontalDivider()
}

@Composable
private fun DurationText(minutes: Int, prominent: Boolean = false) {
    val hours = minutes / 60
    val rest = minutes % 60
    val spoken = listOfNotNull(
        if (hours > 0) "$hours " + if (hours == 1) "hour" else "hours" else null,
        if (rest > 0 || hours == 0) "$rest minutes" else null
    ).joinToString(" ")
    Text(durationLabel(minutes), Modifier.semantics { contentDescription = spoken },
        style = if (prominent) MaterialTheme.typography.headlineLarge else MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold)
}
