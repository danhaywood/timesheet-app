package com.danhaywood.timesheetapp

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.rememberTextMeasurer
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
                    Text("Project", style = MaterialTheme.typography.labelLarge)
                    val options = if (entry.project.active) day.activeProjects
                        else listOf(entry.project) + day.activeProjects
                    val measurer = rememberTextMeasurer()
                    val labelStyle = MaterialTheme.typography.labelLarge
                    FlowRow(Modifier.fillMaxWidth(), maxItemsInEachRow = 2,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (option in options) {
                            val name = option.name + if (option.active) "" else " (inactive)"
                            val size = measurer.measure(name, style = labelStyle).size
                            val label = with(LocalDensity.current) {
                                Modifier.sizeIn(minWidth = size.width.toDp() + 2.dp,
                                    minHeight = size.height.toDp() + 2.dp)
                            }
                            FilterChip(
                                selected = option == value.project,
                                enabled = enabled,
                                onClick = { draft.change(value.copy(project = option)) },
                                modifier = Modifier.testTag("choose-${option.name}"),
                                leadingIcon = {
                                    Spacer(Modifier.size(10.dp).background(option.color, CircleShape))
                                },
                                label = { Text(name, label, style = labelStyle) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = value.description,
                        onValueChange = { draft.change(value.copy(description = it)) },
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
                    Button(enabled = enabled, onClick = {
                        if (value == entry) close() else draft.problem = day.save(value)
                    }) { Text("Save") }
                }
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
