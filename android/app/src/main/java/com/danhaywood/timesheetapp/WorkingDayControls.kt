package com.danhaywood.timesheetapp

import android.app.DatePickerDialog
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
internal fun DateControls(screen: WorkingTimeline, enabled: Boolean, modifier: Modifier, compact: Boolean) {
    val date = screen.date
    var picking by remember(date) { mutableStateOf(false) }
    val context = LocalContext.current
    if (picking && enabled) {
        DisposableEffect(date) {
            val dialog = DatePickerDialog(context, { _, year, month, day ->
                screen.select(LocalDate.of(year, month + 1, day))
            }, date.year, date.monthValue - 1, date.dayOfMonth)
            dialog.setOnDismissListener { picking = false }
            dialog.show()
            onDispose { dialog.dismiss() }
        }
    }
    val fullDate = date.format(DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", Locale.UK))
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        IconButton(
            onClick = { screen.select(date.minusDays(1)) }, enabled = enabled,
            modifier = Modifier.semantics { contentDescription = "Previous day" }
        ) { Text("‹", style = MaterialTheme.typography.headlineMedium) }
        TextButton(
            onClick = { picking = true }, enabled = enabled,
            modifier = Modifier.weight(1f).semantics { contentDescription = fullDate }, contentPadding = PaddingValues(0.dp)
        ) {
            Text(if (compact) date.format(DateTimeFormatter.ofPattern("d MMM", Locale.UK)) else fullDate,
                style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        }
        IconButton(
            onClick = { screen.select(date.plusDays(1)) }, enabled = enabled,
            modifier = Modifier.semantics { contentDescription = "Next day" }
        ) { Text("›", style = MaterialTheme.typography.headlineMedium) }
    }
}

@Composable
internal fun StorageBar(screen: WorkingTimeline, actions: Boolean = false, enabled: Boolean = true) {
    val status = screen.status
    val failed = status == StorageStatus.ReadFailed || status == StorageStatus.SaveFailed
    val message = when (status) {
        StorageStatus.Loading -> "Loading…"
        StorageStatus.Saving -> "Saving…"
        StorageStatus.ReadFailed -> "Couldn’t read day"
        StorageStatus.SaveFailed -> "Couldn’t save edit"
        StorageStatus.Ready -> if (screen.day?.deleted == true) "Deleted · Undo to restore" else "Saved on this device only"
        StorageStatus.Refreshed -> if (screen.editorConflict) "Day changed · Edit not saved. Reopen to review."
            else "Day changed · Reloaded from this device"
    }
    val switchable = actions && screen.editable && screen.connection != null
    if (switchable) {
        FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
            itemVerticalAlignment = Alignment.CenterVertically) {
            SourceSelector(screen, enabled)
            LocalActions(screen, enabled)
        }
    }
    Row(Modifier.fillMaxWidth().heightIn(min = if (switchable) 0.dp else 48.dp), verticalAlignment = Alignment.CenterVertically) {
        FlowRow(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(message, Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                style = MaterialTheme.typography.labelMedium,
                color = if (failed) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant)
            if (actions) screen.pendingCount?.let { count ->
                Text(if (count == 1) "1 edit pending sync" else "$count edits pending sync",
                    Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    style = MaterialTheme.typography.labelMedium,
                    color = if (count == 0) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary)
            }
        }
        if (actions && screen.editable && !switchable) {
            LocalActions(screen, enabled)
        }
        if (failed) TextButton(onClick = screen::retry) { Text("Retry") }
        if (status == StorageStatus.SaveFailed) TextButton(onClick = screen::discard) { Text("Discard") }
    }
}

@Composable
private fun LocalActions(screen: WorkingTimeline, enabled: Boolean) {
    Row {
        TextButton(enabled = enabled && screen.canReport, onClick = screen::openTotals) { Text("Totals") }
        TextButton(enabled = enabled && screen.canManage, onClick = screen::openProjects) { Text("Projects") }
    }
}
