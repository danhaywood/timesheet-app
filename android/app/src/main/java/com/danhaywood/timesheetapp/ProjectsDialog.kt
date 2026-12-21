package com.danhaywood.timesheetapp

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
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
                if (manager.showClients) {
                    ClientDirectory(screen, manager)
                    return@Column
                }
                val draft = manager.draft
                Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    TextButton(enabled = !manager.saving, onClick = screen::backFromProjects) {
                        Text(if (draft == null) "Done" else "Cancel")
                    }
                    Spacer(Modifier.weight(1f))
                    if (draft == null) {
                        TextButton(onClick = manager::openClients) { Text("Clients") }
                        Button(enabled = screen.editable, onClick = { manager.edit(null) }) { Text("Add project") }
                    } else {
                        Button(enabled = !manager.saving && screen.editable, onClick = screen::saveProject) {
                            Text(if (manager.saving && screen.editable) "Saving…" else "Save")
                        }
                    }
                }
                if (!screen.editable) StorageBar(screen)
                CatalogueWarning(manager.error, CatalogueField.Form)
                if (draft == null) ProjectList(screen.day?.projects.orEmpty(), manager)
                else ProjectForm(draft, manager)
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
    val missing = projects.count { it.client == null }
    if (missing > 0) {
        FilterChip(selected = manager.needsClient, onClick = {
            manager.needsClient = !manager.needsClient
            manager.query = ""
        }, label = { Text("Needs client ($missing)") })
    }
    val matches = projects.matching(manager.query).filter { !manager.needsClient || it.client == null }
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
                    supportingContent = {
                        Column {
                            Text(project.client?.let { "Client · ${it.name}" } ?: "Needs client")
                            if (project.aliases.isNotEmpty()) Text(project.aliases.joinToString(" · "))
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
private fun ProjectForm(project: Project, manager: ProjectManager) {
    val enabled = !manager.saving
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(if (manager.original == null) "New project" else "Edit project",
            style = MaterialTheme.typography.headlineMedium)
        OutlinedTextField(
            value = project.name, onValueChange = { manager.change(project.copy(name = it)) },
            keyboardOptions = codeKeyboard, visualTransformation = uppercaseCode,
            isError = manager.error?.field == CatalogueField.ProjectName,
            label = { Text("Project name") }, enabled = enabled, singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("projectName")
        )
        CatalogueWarning(manager.error, CatalogueField.ProjectName)
        if (manager.original != null) {
            Text("Changing the name or colour updates earlier days too.",
                style = MaterialTheme.typography.bodySmall)
        }
        val owner = manager.original?.client
        if (owner == null) {
            OutlinedButton(onClick = manager::openClients, enabled = enabled,
                modifier = Modifier.fillMaxWidth().testTag("projectClient")) {
                Text(project.client?.let { "Client · ${it.name}" } ?: "Choose client (required)")
            }
            CatalogueWarning(manager.error, CatalogueField.Client)
            Text("Once saved, the client is permanent.", style = MaterialTheme.typography.bodySmall)
        } else {
            Text("Client · ${owner.name}", Modifier.testTag("projectClient"))
            CatalogueWarning(manager.error, CatalogueField.Client)
            Text("For another client, create a new project. You can deactivate this one.",
                style = MaterialTheme.typography.bodySmall)
        }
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
                    isError = manager.error?.let { it.field == CatalogueField.Alias && it.index == index } == true,
                    modifier = Modifier.weight(1f).testTag("alias-$index"),
                    singleLine = true, enabled = enabled
                )
                TextButton(enabled = enabled, onClick = {
                    manager.change(project.copy(aliases = project.aliases.filterIndexed { i, _ -> i != index }))
                }) { Text("Remove") }
            }
            CatalogueWarning(manager.error, CatalogueField.Alias, index)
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
