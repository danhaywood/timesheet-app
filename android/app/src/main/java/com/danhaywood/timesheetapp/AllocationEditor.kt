package com.danhaywood.timesheetapp

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

@Composable
internal fun AllocationEditor(entry: Allocation, day: TimelineDay, screen: WorkingTimeline?, close: () -> Unit) {
    var project by remember(entry) { mutableStateOf(entry.project) }
    var description by remember(entry) { mutableStateOf(entry.description) }
    var deleting by remember(entry) { mutableStateOf(false) }
    val enabled = screen?.editable != false
    if (deleting && enabled) {
        AlertDialog(
            onDismissRequest = { deleting = false },
            title = { Text("Delete allocation?") },
            text = { Text("Remove ${entry.project.name} from ${entry.timeRange}?") },
            confirmButton = {
                TextButton(onClick = {
                    day.delete(entry)
                    close()
                }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { deleting = false }) { Text("Cancel") } }
        )
        return
    }
    AlertDialog(
        onDismissRequest = close,
        title = {
            Column {
                Text(entry.timeRange)
                if (screen != null && !enabled) StorageBar(screen)
            }
        },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text("Project", style = MaterialTheme.typography.labelLarge)
                if (!entry.project.active) {
                    FilterChip(
                        selected = project == entry.project,
                        onClick = { project = entry.project },
                        label = { Text("${entry.project.name} (inactive)") }
                    )
                }
                day.activeProjects.chunked(2).forEach { pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        pair.forEach { option ->
                            FilterChip(
                                selected = option == project,
                                onClick = { project = option },
                                modifier = Modifier.weight(1f).testTag("choose-${option.name}"),
                                leadingIcon = {
                                    Spacer(Modifier.size(10.dp).background(option.color, CircleShape))
                                },
                                label = { Text(option.name) }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = description, onValueChange = { description = it },
                    modifier = Modifier.fillMaxWidth().testTag("description"),
                    label = { Text("Description") }, maxLines = 3
                )
            }
        },
        confirmButton = {
            Button(enabled = enabled, onClick = {
                if (day.save(entry.copy(project = project, description = description)) == null) close()
            }) { Text("Save") }
        },
        dismissButton = {
            Row {
                TextButton(enabled = enabled, onClick = { deleting = true }) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
                TextButton(onClick = close) { Text("Cancel") }
            }
        }
    )
}
