package com.danhaywood.timesheetapp

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.clearAndSetSemantics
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
                manager.tickets?.let {
                    ClientTickets(screen, manager, it)
                    return@Column
                }
                if (manager.showClients) {
                    ClientDirectory(screen, manager)
                    return@Column
                }
                val draft = manager.draft
                val savingStar = draft == null && screen.favourites.saving
                Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    TextButton(enabled = !manager.saving && !savingStar, onClick = screen::backFromProjects) {
                        Text(if (draft == null) "Done" else "Cancel")
                    }
                    Spacer(Modifier.weight(1f))
                    if (draft == null) {
                        TextButton(enabled = !savingStar, onClick = manager::openClients) { Text("Clients") }
                        Button(enabled = screen.editable && !savingStar, onClick = { manager.edit(null) }) { Text("Add project") }
                    } else {
                        Button(enabled = !manager.saving && screen.editable, onClick = screen::saveProject) {
                            Text(if (manager.saving && screen.editable) "Saving…" else "Save")
                        }
                    }
                }
                if (!screen.editable) StorageBar(screen)
                CatalogueWarning(manager.error, CatalogueField.Form)
                if (draft == null) ProjectList(screen.day?.projects.orEmpty(), manager, screen.favourites)
                else ProjectForm(draft, manager)
            }
        }
    }
}

@Composable
private fun ProjectList(projects: List<Project>, manager: ProjectManager, favourites: FavouriteState) {
    favourites.failure?.let { error ->
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(error, Modifier.weight(1f), color = MaterialTheme.colorScheme.error)
            TextButton(onClick = { favourites.retry() }, enabled = !favourites.busy) { Text("Retry") }
        }
    }
    Text("Projects", style = MaterialTheme.typography.headlineMedium)
    OutlinedTextField(
        value = manager.query, onValueChange = { manager.query = it },
        singleLine = true, label = { Text("Search codes and descriptions") },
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
            val group = matches.filter { it.active == active }.displayOrder(favourites.ids)
            if (group.isEmpty()) continue
            item {
                Text(if (active) "Active" else "Inactive", Modifier.padding(vertical = 10.dp),
                    color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleSmall)
            }
            items(group, key = { it.id.toString() }) { project ->
                ListItem(
                    headlineContent = { Text(project.code) },
                    leadingContent = { Spacer(Modifier.size(18.dp).background(project.color, CircleShape)) },
                    supportingContent = {
                        Column {
                            Text(project.client?.let { "Client · ${it.name}" } ?: "Needs client")
                            project.description?.let { Text(it, maxLines = 2) }
                        }
                    },
                    trailingContent = {
                        val starred = project.id in favourites.ids
                        IconToggleButton(
                            checked = starred,
                            enabled = !favourites.busy && favourites.failure == null,
                            onCheckedChange = { favourites.toggle(project) },
                            modifier = Modifier.size(48.dp).semantics {
                                contentDescription = if (starred) "Remove ${project.code} from favourites"
                                    else "Add ${project.code} to favourites"
                            }
                        ) {
                            Text(if (starred) "★" else "☆", Modifier.clearAndSetSemantics {},
                                style = MaterialTheme.typography.headlineSmall)
                        }
                    },
                    modifier = Modifier.clickable(enabled = !favourites.saving, onClickLabel = "Edit project") { manager.edit(project) }
                )
                HorizontalDivider()
            }
        }
    }
}

@Composable
private fun ProjectForm(project: Project, manager: ProjectManager) {
    val enabled = !manager.saving
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(if (manager.original == null) "New project" else "Edit project",
            style = MaterialTheme.typography.headlineMedium)
        if (manager.original == null) {
            OutlinedTextField(project.code, {
                manager.change(project.copy(code = it))
            }, label = { Text("Project code") },
                isError = manager.error?.field == CatalogueField.ProjectCode,
                visualTransformation = uppercaseCode, keyboardOptions = codeKeyboard,
                singleLine = true, enabled = enabled,
                modifier = Modifier.fillMaxWidth().testTag("projectCode"))
        } else Text("Project code · ${project.code}", Modifier.testTag("projectCode"))
        CatalogueWarning(manager.error, CatalogueField.ProjectCode)
        if (manager.original != null) {
            Text("Changing the colour updates earlier days too.",
                style = MaterialTheme.typography.bodySmall)
        }
        val owner = manager.original?.client ?: manager.parent?.clientOriginal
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
            Text(if (manager.parent != null) "Once saved, the client is permanent."
                else "For another client, create a new project. You can deactivate this one.",
                style = MaterialTheme.typography.bodySmall)
        }
        ProjectColour(project, enabled) { manager.change(project.copy(argb = it)) }
        OutlinedTextField(project.description.orEmpty(), {
            manager.change(project.copy(description = it))
        }, label = { Text("Description (optional)") }, enabled = enabled, minLines = 2, maxLines = 5,
            modifier = Modifier.fillMaxWidth().testTag("projectDescription"))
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
