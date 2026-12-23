package com.danhaywood.timesheetapp

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

@Composable
internal fun ClientDirectory(screen: WorkingTimeline, manager: ProjectManager) {
    val draft = manager.clientDraft
    val picking = manager.draft != null
    val enabled = !manager.saving && screen.editable
    val counts = screen.day?.projects.orEmpty().groupingBy { it.client?.id }.eachCount()
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        TextButton(enabled = !manager.saving, onClick = screen::backFromProjects) {
            Text(if (draft == null) "Back" else "Cancel")
        }
        Spacer(Modifier.weight(1f))
        if (draft == null) {
            Button(enabled = enabled, onClick = { manager.editClient(null) }) { Text("Add client") }
        } else {
            Button(enabled = enabled, onClick = { screen.saveClient() }) { Text("Save client") }
        }
    }
    if (!screen.editable) StorageBar(screen)
    CatalogueWarning(manager.error, CatalogueField.Form)
    if (draft == null) {
        Text(if (picking) "Choose client" else "Clients", style = MaterialTheme.typography.headlineMedium)
        OutlinedTextField(manager.clientQuery, { manager.clientQuery = it },
            label = { Text("Search clients") }, singleLine = true,
            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp).testTag("clientSearch"))
        val matches = screen.clients.filter { manager.clientQuery.nameKey() in it.name.nameKey() }
        LazyColumn {
            if (matches.isEmpty()) item { Text("No clients found. Add a client to continue.") }
            items(matches, key = { it.id.toString() }) { client ->
                val count = counts[client.id] ?: 0
                ListItem(
                    headlineContent = { Text(client.name) },
                    supportingContent = {
                        Text(buildString {
                            append(if (count == 1) "1 project" else "$count projects")
                            if (picking && manager.draft?.client?.id == client.id) append(" · Selected")
                            if (!client.included) append(" · Excluded from client totals")
                        })
                    },
                    trailingContent = {
                        if (picking) {
                            TextButton(enabled = enabled, onClick = { manager.editClient(client) },
                                modifier = Modifier.testTag("editClient-${client.code}")) {
                                Text("Edit")
                            }
                        } else Text("Edit")
                    },
                    modifier = Modifier.clickable(enabled = enabled) {
                        if (picking) manager.selectClient(client) else manager.editClient(client)
                    }
                )
                HorizontalDivider()
            }
        }
        return
    }
    Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(if (manager.clientOriginal == null) "New client" else "Edit client",
            style = MaterialTheme.typography.headlineMedium)
        OutlinedTextField(draft.name, {
            manager.error = null
            manager.clientDraft = draft.copy(name = it, ticketPrefix =
                if (manager.clientOriginal == null && !manager.prefixEdited) defaultTicketPrefix(it) else draft.ticketPrefix)
        }, label = { Text("Client name") }, singleLine = true, enabled = enabled,
            isError = manager.error?.field == CatalogueField.ClientName,
            modifier = Modifier.fillMaxWidth().testTag("clientName"))
        if (manager.clientOriginal == null) {
            OutlinedTextField(draft.code, {
                manager.error = null
                manager.clientDraft = draft.copy(code = it)
            }, label = { Text("Client code") },
                placeholder = { Text(draft.name.displayName().uppercase()) },
                visualTransformation = uppercaseCode, keyboardOptions = codeKeyboard,
                singleLine = true, enabled = enabled,
                modifier = Modifier.fillMaxWidth().testTag("clientCode"))
        } else Text("Client code · ${draft.code}")
        CatalogueWarning(manager.error, CatalogueField.ClientName)
        OutlinedTextField(draft.ticketPrefix.orEmpty(), {
            manager.error = null
            manager.prefixEdited = true
            manager.clientDraft = draft.copy(ticketPrefix = it)
        }, label = { Text("Default ticket prefix (optional)") }, singleLine = true, enabled = enabled,
            visualTransformation = uppercaseCode, keyboardOptions = codeKeyboard,
            isError = draft.prefixTooLong,
            modifier = Modifier.fillMaxWidth().testTag("clientTicketPrefix"))
        CatalogueWarning(manager.error, CatalogueField.TicketPrefix)
        ListItem(
            headlineContent = { Text("Include in client totals") },
            supportingContent = { Text("Applies to all months. By project always shows all recorded time.") },
            trailingContent = { Switch(draft.included, onCheckedChange = null) },
            modifier = Modifier.toggleable(draft.included, enabled, Role.Switch) {
                manager.clientDraft = draft.copy(included = it)
            }
        )
        if (manager.clientOriginal != null) {
            val client = checkNotNull(manager.clientOriginal)
            val active = screen.day?.activeProjects.orEmpty().filter { it.client?.id == client.id }
            HorizontalDivider()
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Active projects", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                OutlinedButton(enabled = enabled, onClick = screen::addClientProject) { Text("Add project") }
            }
            if (active.isEmpty()) Text("No active projects")
            for (project in active) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(shape = CircleShape, color = project.color,
                        modifier = Modifier.size(14.dp)) {}
                    Text(project.code, Modifier.padding(start = 12.dp))
                }
            }
            HorizontalDivider()
            screen.day?.let { day ->
                val recent = remember(day, day.book, day.entries, client, screen.date) {
                    day.book.recentForClient(client, screen.date, day)
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Recent tickets", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                    OutlinedButton(enabled = enabled, onClick = { manager.tickets = TicketDirectory(client) }) {
                        Text("View all")
                    }
                }
                if (recent.isEmpty()) Text("No tickets used yet")
                for (ticket in recent) {
                    ListItem(
                        headlineContent = { Text(ticket.number) },
                        supportingContent = { if (ticket.title.isNotBlank()) Text(ticket.title) },
                        modifier = Modifier.clickable(enabled = enabled) {
                            manager.tickets = TicketDirectory(client).also { it.selected = ticket }
                        }
                    )
                }
                HorizontalDivider()
            }
            val used = (counts[draft.id] ?: 0) > 0
            val hasTickets = screen.day?.book?.tickets?.values?.any { it.clientId == draft.id } == true
            if (hasTickets) Text("This client owns saved tickets and cannot be removed.")
            if (used) Text("This client has linked projects, including any inactive ones, and cannot be removed.")
            OutlinedButton(enabled = enabled && !used && !hasTickets, onClick = { screen.saveClient(remove = true) }) {
                Text("Remove client")
            }
            CatalogueWarning(manager.error, CatalogueField.RemoveClient)
        }
    }
}
