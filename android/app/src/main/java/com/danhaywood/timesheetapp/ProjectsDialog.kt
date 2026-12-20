package com.danhaywood.timesheetapp

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

@Composable
internal fun ProjectsDialog(screen: WorkingTimeline, manager: ProjectManager) {
    Dialog(
        onDismissRequest = screen::backFromProjects,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(Modifier.fillMaxSize()) {
            Column(Modifier.safeDrawingPadding().imePadding().padding(horizontal = 16.dp)) {
                val draft = manager.draft
                Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    TextButton(enabled = !manager.saving, onClick = screen::backFromProjects) {
                        Text(if (draft == null) "Done" else "Cancel")
                    }
                    Spacer(Modifier.weight(1f))
                    if (draft == null) {
                        Button(enabled = screen.editable, onClick = { manager.edit(null) }) { Text("Add project") }
                    } else {
                        Button(enabled = !manager.saving && screen.editable, onClick = screen::saveProject) {
                            Text(if (manager.saving && screen.editable) "Saving…" else "Save")
                        }
                    }
                }
                if (!screen.editable) StorageBar(screen)
                manager.error?.let {
                    Text(it, Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                        color = MaterialTheme.colorScheme.error)
                }
                if (draft == null) ProjectList(screen.day?.projects.orEmpty(), manager)
                else ProjectForm(draft, manager, screen.day?.projects.orEmpty().clientNames())
            }
        }
    }
}

@Composable
private fun ProjectList(projects: List<Project>, manager: ProjectManager) {
    Text("Projects", style = MaterialTheme.typography.headlineMedium)
    OutlinedTextField(
        value = manager.query, onValueChange = { manager.query = it },
        singleLine = true, label = { Text("Search names and aliases") },
        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp).testTag("projectSearch")
    )
    val matches = projects.matching(manager.query)
    LazyColumn(Modifier.fillMaxWidth()) {
        if (matches.isEmpty()) item { Text("No matching projects") }
        for (active in listOf(true, false)) {
            val group = matches.filter { it.active == active }
            if (group.isEmpty()) continue
            item {
                Text(if (active) "Active" else "Inactive", Modifier.padding(vertical = 10.dp),
                    color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleSmall)
            }
            items(group, key = { it.id.toString() }) { project ->
                ListItem(
                    headlineContent = { Text(project.name) },
                    leadingContent = { Spacer(Modifier.size(18.dp).background(project.color, CircleShape)) },
                    supportingContent = if (project.client == null && project.aliases.isEmpty()) null else {
                        {
                            Column {
                                project.client?.let { Text("Client · $it") }
                                if (project.aliases.isNotEmpty()) Text(project.aliases.joinToString(" · "))
                            }
                        }
                    },
                    trailingContent = { Text(if (active) "Edit" else "Inactive") },
                    modifier = Modifier.clickable(onClickLabel = "Edit project") { manager.edit(project) }
                )
                HorizontalDivider()
            }
        }
    }
}

private val swatches = listOf("Blue", "Teal", "Amber", "Purple", "Rose", "Slate")
    .zip(Project.entries.map { it.argb })

@Composable
private fun ClientField(project: Project, manager: ProjectManager, clients: List<String>) {
    var focused by remember { mutableStateOf(false) }
    val focus = LocalFocusManager.current
    val text = project.client.orEmpty()
    OutlinedTextField(
        value = text,
        onValueChange = { manager.change(project.copy(client = it)) },
        label = { Text("Client (optional)") },
        supportingText = { Text("Applies to all months, including earlier work.") },
        trailingIcon = if (text.isEmpty()) null else {
            { TextButton(enabled = !manager.saving, onClick = { manager.change(project.copy(client = null)) }) {
                Text("Clear")
            } }
        },
        singleLine = true, enabled = !manager.saving,
        modifier = Modifier.fillMaxWidth().testTag("projectClient").onFocusChanged { focused = it.isFocused }
    )
    val matches = clients.filter { text.nameKey() in it.nameKey() && it != text }
    if (focused && matches.isNotEmpty()) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(matches) { name ->
                SuggestionChip(label = { Text(name) }, onClick = {
                    manager.change(project.copy(client = name))
                    focus.clearFocus()
                })
            }
        }
    }
}

@Composable
private fun ProjectForm(project: Project, manager: ProjectManager, clients: List<String>) {
    val enabled = !manager.saving
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(if (manager.original == null) "New project" else "Edit project",
            style = MaterialTheme.typography.headlineMedium)
        OutlinedTextField(
            value = project.name, onValueChange = { manager.change(project.copy(name = it)) },
            label = { Text("Project name") }, enabled = enabled, singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("projectName")
        )
        if (manager.original != null) {
            Text("Changing the name or colour updates earlier days too.",
                style = MaterialTheme.typography.bodySmall)
        }
        ClientField(project, manager, clients)
        Text("Colour", style = MaterialTheme.typography.titleMedium)
        Column(Modifier.selectableGroup()) {
            swatches.chunked(2).forEach { pair ->
                Row {
                    for ((name, argb) in pair) {
                        val selected = project.argb == argb
                        Row(Modifier.weight(1f).heightIn(min = 48.dp)
                            .selectable(selected, enabled, Role.RadioButton) {
                                manager.change(project.copy(argb = argb))
                            }, verticalAlignment = Alignment.CenterVertically) {
                            Spacer(Modifier.size(20.dp).background(Color(argb), CircleShape))
                            Text(name, Modifier.padding(start = 8.dp).weight(1f, fill = false))
                            if (selected) Text("✓", Modifier.padding(horizontal = 8.dp))
                        }
                    }
                }
            }
        }
        Text("Aliases", style = MaterialTheme.typography.titleMedium)
        project.aliases.forEachIndexed { index, value ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = value, label = { Text("Alias ${index + 1}") },
                    onValueChange = {
                        val aliases = project.aliases.toMutableList()
                        aliases[index] = it
                        manager.change(project.copy(aliases = aliases))
                    },
                    modifier = Modifier.weight(1f).testTag("alias-$index"),
                    singleLine = true, enabled = enabled
                )
                TextButton(enabled = enabled, onClick = {
                    manager.change(project.copy(aliases = project.aliases.filterIndexed { i, _ -> i != index }))
                }) { Text("Remove") }
            }
        }
        OutlinedButton(enabled = enabled, onClick = {
            manager.change(project.copy(aliases = project.aliases + ""))
        }) { Text("Add alias") }
        if (manager.original != null) {
            HorizontalDivider()
            ListItem(
                headlineContent = { Text(if (project.active) "Active" else "Inactive") },
                supportingContent = { Text("Only active projects appear in the palette.") },
                trailingContent = { Switch(checked = project.active, onCheckedChange = null) },
                modifier = Modifier.toggleable(project.active, enabled, Role.Switch) {
                    manager.change(project.copy(active = it))
                }.testTag("projectActive")
            )
        }
    }
}
