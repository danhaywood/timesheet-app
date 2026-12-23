package com.danhaywood.timesheetapp

import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.foundation.border
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

@Composable
internal fun AllocationEditor(draft: AllocationDraft, day: TimelineDay, screen: WorkingTimeline?) {
    val entry = draft.original
    val value = draft.value
    val enabled = screen?.editable != false
    fun close() { if (enabled) day.editor = null }
    Dialog(onDismissRequest = ::close, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.safeDrawingPadding().imePadding().padding(12.dp)
                .widthIn(max = 560.dp).fillMaxWidth(),
            shape = MaterialTheme.shapes.extraLarge
        ) {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                Text("${value.timeRange} · ${durationLabel(value.end - value.start)}",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
                if (screen != null && !enabled) StorageBar(screen)
                draft.problem?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
                    if (draft.slots > 1) TimeControls(draft, enabled)
                    else Text("Times fixed by adjacent entries", style = MaterialTheme.typography.bodySmall)
                    ProjectField(draft, day, enabled)
                    TicketField(draft, day, screen?.date ?: SampleDay.date, enabled)
                    OutlinedTextField(
                        value = value.description,
                        onValueChange = { draft.change(value.copy(description = it, nullNotes = false)) },
                        modifier = Modifier.fillMaxWidth().testTag("description").padding(bottom = 8.dp),
                        enabled = enabled, label = { Text("Description") }, maxLines = 3
                    )
                }
                FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                    itemVerticalAlignment = Alignment.CenterVertically) {
                    TextButton(enabled = enabled, onClick = { day.delete(entry) }) {
                        Text("Delete", color = MaterialTheme.colorScheme.error)
                    }
                    TextButton(enabled = enabled, onClick = ::close) { Text("Cancel") }
                    val eligible = draft.selected(day.book).all { it.clientId == value.project.client?.id }
                    Button(enabled = enabled && eligible && draft.review.isEmpty(), onClick = {
                        val changes = draft.changes(day.book)
                        if (value == entry && changes.isEmpty()) close()
                        else draft.problem = day.save(value, changes)
                    }) { Text("Save") }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProjectField(draft: AllocationDraft, day: TimelineDay, enabled: Boolean) {
    val active = day.activeProjects
    val original = draft.original.project
    val current = draft.value.project
    val options = if (original.active) active else listOf(original) + active
    val canChoose = enabled && options.size > 1
    var expanded by remember(draft, canChoose) { mutableStateOf(false) }
    val keyboard = LocalSoftwareKeyboardController.current
    fun label(project: Project) = day.label(project) + if (project.active) "" else " (inactive)"

    Text("Project", style = MaterialTheme.typography.labelLarge)
    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = {
            if (it) keyboard?.hide()
            expanded = it
        }
    ) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 56.dp)
                .testTag("projectField")
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, enabled = canChoose)
                .focusable(enabled = canChoose)
                .semantics(mergeDescendants = true) { contentDescription = "Project, ${label(current)}" }
                .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.small)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Spacer(Modifier.size(14.dp).background(current.color, CircleShape))
            Text(label(current), Modifier.weight(1f))
            if (canChoose) ExposedDropdownMenuDefaults.TrailingIcon(expanded)
        }
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false },
            modifier = Modifier.heightIn(max = 320.dp)) {
            for (option in options) {
                val chosen = current.id == option.id
                DropdownMenuItem(
                    text = { Text(label(option)) },
                    leadingIcon = { Spacer(Modifier.size(14.dp).background(option.color, CircleShape)) },
                    trailingIcon = { if (chosen) Text("✓", Modifier.clearAndSetSemantics {}) },
                    modifier = Modifier.testTag("choose-${day.label(option)}").semantics { selected = chosen },
                    onClick = {
                        draft.change(draft.value.copy(project = option))
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
private fun TimeControls(draft: AllocationDraft, enabled: Boolean) {
    val value = draft.value
    val step = GridHours.interval
    RangeSlider(
        value = value.start.toFloat()..value.end.toFloat(),
        valueRange = draft.lower.toFloat()..draft.upper.toFloat(),
        steps = draft.slots - 1,
        enabled = enabled,
        onValueChange = { range ->
            if (kotlin.math.abs(range.start - value.start) > 0.5f) draft.adjust(true, range.start)
            else draft.adjust(false, range.endInclusive)
        },
        modifier = Modifier.fillMaxWidth().testTag("timeRange")
    )
    Row(Modifier.fillMaxWidth()) {
        Text(time(draft.lower), style = MaterialTheme.typography.labelSmall)
        Spacer(Modifier.weight(1f))
        Text(time(draft.upper), style = MaterialTheme.typography.labelSmall)
    }
    for (start in listOf(true, false)) {
        val label = if (start) "Start" else "End"
        val minute = if (start) value.start else value.end
        val min = if (start) draft.lower else value.start + step
        val max = if (start) value.end - step else draft.upper
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("$label  ${time(minute)}", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            for (earlier in listOf(true, false)) {
                val target = if (earlier) minute - step else minute + step
                val action = if (earlier) "earlier" else "later"
                IconButton(enabled = enabled && target in min..max,
                    onClick = { draft.adjust(start, target.toFloat()) },
                    modifier = Modifier.semantics {
                        contentDescription = "$label 15 minutes $action"
                        stateDescription = time(minute)
                    }) { Text(if (earlier) "−" else "+", style = MaterialTheme.typography.titleLarge) }
            }
        }
    }
}
