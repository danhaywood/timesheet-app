package com.danhaywood.timesheetapp

import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HeaderHint(label: String, content: @Composable () -> Unit) {
    TooltipBox(
        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
        tooltip = { PlainTooltip { Text(label) } },
        state = rememberTooltipState(),
        content = content
    )
}

@Composable
internal fun HeaderIcon(
    icon: Int, label: String, enabled: Boolean, selected: Boolean? = null,
    action: () -> Unit
) {
    HeaderHint(label) {
        IconButton(onClick = action, enabled = enabled,
            modifier = Modifier.size(48.dp).semantics {
                contentDescription = label
                if (selected != null) this.selected = selected
            }) {
            val active = selected == true
            val shape = if (active) Modifier.background(MaterialTheme.colorScheme.primaryContainer, CircleShape)
                else Modifier
            Box(shape.size(40.dp), contentAlignment = Alignment.Center) {
                Icon(painterResource(icon), null)
                if (active) Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 2.dp)
                    .size(4.dp).background(LocalContentColor.current, CircleShape))
            }
        }
    }
}

@Composable
internal fun WorkingHeaderRow(screen: WorkingTimeline, navigate: Boolean, safe: Boolean, history: @Composable () -> Unit) {
    val connection = screen.connection
    val preview = connection?.preview
    val server = preview?.server == true
    var configure by rememberSaveable { mutableStateOf(false) }
    if (configure && connection != null) ConnectionDialog(connection) { configure = false }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        // Seven 48 dp controls plus the date in compact mode. The second segment adds 48 dp.
        val dateWidth = 60.dp * LocalDensity.current.fontScale.coerceAtLeast(1f)
        val both = maxWidth >= dateWidth + 384.dp
        FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
            itemVerticalAlignment = Alignment.CenterVertically) {
            DateControls(screen, navigate, Modifier.width(dateWidth + 96.dp), compact = true)
            HeaderIcon(R.drawable.ic_today, "Today", navigate && screen.date != screen.today) {
                screen.refreshToday()
                screen.select(screen.today)
            }
            Row(Modifier.width(96.dp), horizontalArrangement = Arrangement.Center) {
                if (server) {
                    HeaderIcon(R.drawable.ic_refresh, "Refresh", preview.cached != null) {
                        preview.show(screen.date, refresh = true)
                    }
                } else history()
            }
            if (connection != null) {
                val canSwitch = server || (safe && !connection.updating && !connection.checking)
                fun switch(toServer: Boolean) {
                    if (!toServer) connection.preview.local()
                    else if (!connection.bound) configure = true
                    else connection.preview.show(screen.date)
                }
                if (both) {
                    Row(Modifier.selectableGroup().background(MaterialTheme.colorScheme.surfaceContainerHigh, CircleShape)) {
                        HeaderIcon(R.drawable.ic_phone, "Local", canSwitch, !server) { switch(false) }
                        HeaderIcon(R.drawable.ic_cloud, "Server", canSwitch, server) { switch(true) }
                    }
                } else {
                    HeaderIcon(if (server) R.drawable.ic_cloud else R.drawable.ic_phone,
                        if (server) "Server, switch to Local" else "Local, switch to Server", canSwitch) {
                        switch(!server)
                    }
                }
            }
            TimelineMenu(screen, safe || server)
        }
    }
}

@Composable
private fun TimelineMenu(screen: WorkingTimeline, enabled: Boolean) {
    var open by remember { mutableStateOf(false) }
    var about by rememberSaveable { mutableStateOf(false) }
    var configure by rememberSaveable { mutableStateOf(false) }
    val connection = screen.connection
    val preview = connection?.preview
    val week = preview?.cached.takeIf { preview?.server == true }
    val other = remember(week, screen.date) {
        week?.activities(screen.date)?.filterNot { it.onGrid }.orEmpty()
    }
    var listOpen by remember(week, screen.date) { mutableStateOf(false) }
    if (listOpen) ActivityDetails(other) { listOpen = false }
    if (about) AboutDialog(connection) { about = false }
    if (configure && connection != null) ConnectionDialog(connection) { configure = false }
    connection?.refreshStatus?.let { state ->
        CatalogueDialog(state, connection::dismissRefresh, {
            connection.dismissRefresh()
            configure = true
        }, screen::refreshCatalogue, screen::confirmAssociation)
    }
    Box {
        HeaderIcon(R.drawable.ic_more, "More options", enabled) { open = true }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            @Composable
            fun item(label: String, available: Boolean = true, action: () -> Unit) {
                DropdownMenuItem(text = { Text(label) }, enabled = available, onClick = {
                    open = false
                    action()
                })
            }
            if (preview?.server != true) {
                item("Projects", screen.canManage, screen::openProjects)
                item("Totals", screen.canReport, screen::openTotals)
                if (connection != null) item("Sync",
                    enabled && !connection.checking && !connection.updating, screen::refreshCatalogue)
            } else if (other.isNotEmpty()) item("Off grid (${other.size})") { listOpen = true }
            if (connection != null) item("Connection") { configure = true }
            item("About") { about = true }
        }
    }
}

@Composable
internal fun TimelineStatus(screen: WorkingTimeline, modifier: Modifier) {
    val preview = screen.connection?.preview
    val server = preview?.server == true
    val week = preview?.cached
    val connection = screen.connection
    val coordinator = connection?.coordinator
    val dashboard = coordinator?.let { remember(it) { it.db.watchDashboard() }.collectAsState(null).value }
    val running = coordinator?.running?.collectAsState()?.value == true
    val offline = connection?.runtime?.offline?.collectAsState()?.value == true
    val state = dashboard?.state
    val count = dashboard?.saves?.size ?: screen.pendingCount
    val title: String
    val subtitle: String
    val detail: String
    if (server) {
        title = "Read-only"
        subtitle = week?.fetched?.format(DateTimeFormatter.ofPattern("HH:mm"))
            ?: if (preview.failure == null) "Loading…" else "Unavailable"
        detail = if (week == null) preview.failure?.message ?: "Loading server week…"
            else "${week.week.owner.name} · Fetched " + week.fetched.format(DateTimeFormatter.ofPattern("d MMM yyyy HH:mm"))
    } else {
        title = when {
            screen.status == StorageStatus.Loading -> "Loading…"
            screen.day?.deleted == true -> "Deleted"
            screen.status == StorageStatus.Refreshed && screen.editorConflict -> "Edit not saved"
            screen.status == StorageStatus.Refreshed -> "Reloaded"
            screen.status == StorageStatus.SaveFailed -> "Save failed"
            screen.status == StorageStatus.ReadFailed -> "Read failed"
            screen.status == StorageStatus.Saving -> "Saving…"
            state?.reconnect == true -> "Reconnect"
            state?.review == true || (dashboard?.blocked ?: 0) > 0 -> "Needs attention"
            running -> "Syncing"
            offline -> "Offline"
            state?.failure != null && state.retryAt != null -> "Sync failed"
            count == 0 && state?.completeAt != null && state.failure == null -> "Synced"
            else -> "Saved locally"
        }
        subtitle = if (title == "Synced") java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault())
            .format(java.util.Date(checkNotNull(state?.completeAt)))
        else if (count == null) "" else "$count pending"
        detail = when {
            screen.status == StorageStatus.Loading -> "Loading day…"
            screen.day?.deleted == true -> "Deleted · Undo to restore"
            screen.status == StorageStatus.Refreshed && screen.editorConflict -> "Day changed · Edit not saved. Reopen to review."
            screen.status == StorageStatus.Refreshed -> "Day changed · Reloaded from this device"
            !screen.editable -> "Check local storage before syncing"
            else -> "Saved on this device"
        } + when (count) {
            null -> ""
            1 -> "\n1 edit pending sync"
            else -> "\n$count edits pending sync"
        }
    }
    var expanded by remember(server, screen.date) { mutableStateOf(false) }
    Column(modifier.heightIn(min = 48.dp).clickable(onClickLabel = "Show status") { expanded = true }
        .semantics { liveRegion = LiveRegionMode.Polite },
        verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(title, style = MaterialTheme.typography.labelMedium)
        if (subtitle.isNotEmpty()) Text(subtitle, style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary)
    }
    var configure by remember { mutableStateOf(false) }
    if (configure && connection != null) ConnectionDialog(connection) { configure = false }
    screen.reviewMessage?.let { message ->
        AlertDialog(onDismissRequest = { screen.reviewMessage = null }, text = { Text(message) },
            confirmButton = { TextButton(onClick = { screen.reviewMessage = null }) { Text("Close") } })
    }
    if (expanded) AlertDialog(onDismissRequest = { expanded = false },
        title = { Text(if (server) "Server · Read-only" else "Local") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(detail)
                if (!server && dashboard != null && connection != null) {
                    TextButton(onClick = { expanded = false; configure = true }) { Text("Connection") }
                    SyncDashboard(dashboard) { item,key ->
                        expanded = false
                        screen.reviewOutstanding(item,key)
                    }
                }
                if (!server) screen.corrections?.let { source ->
                    val corrections by source.collectAsState(emptyList())
                    var show by rememberSaveable { mutableStateOf(false) }
                    if (corrections.isNotEmpty()) {
                        TextButton(onClick = { show = !show }) { Text("Correction history (${corrections.size})") }
                        if (show) for (item in corrections) {
                            HorizontalDivider()
                            Text(item.record.replaceFirst("/", " ") + " · " + item.field,
                                style = MaterialTheme.typography.titleSmall)
                            Text(java.text.DateFormat.getDateTimeInstance().format(java.util.Date(item.time)))
                            Text("Phone · " + item.local)
                            Text("Web · " + item.web)
                        }
                    }
                }
            }
        },
        dismissButton = {
            if (!server && coordinator != null) TextButton(onClick = {
                expanded = false
                screen.refreshCatalogue()
            }, enabled = screen.syncSafe()) { Text(if (state?.review == true) "Review sync" else "Sync now") }
        },
        confirmButton = { TextButton(onClick = { expanded = false }) { Text("Close") } })
}
