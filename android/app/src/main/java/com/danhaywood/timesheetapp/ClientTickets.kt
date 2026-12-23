package com.danhaywood.timesheetapp

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.style.TextOverflow
import java.util.UUID

internal interface TicketStore {
    suspend fun changeTicket(project: Project, ticket: Ticket, remove: Boolean, protectedIds: Set<UUID>)
}

internal class TicketDirectory(val client: Client) {
    var query by mutableStateOf("")
    var selected by mutableStateOf<Ticket?>(null)
    var creating by mutableStateOf(false)
    var number by mutableStateOf("")
    var title by mutableStateOf("")
    var description by mutableStateOf("")
    var error by mutableStateOf<String?>(null)
    var pending: Ticket? = null
    private var id = UUID.randomUUID()

    fun back(): Boolean {
        if (selected == null && !creating) return false
        selected = null
        creating = false
        number = ""
        title = ""
        description = ""
        error = null
        id = UUID.randomUUID()
        return true
    }

    fun problem(book: TicketBook): String? {
        val code = client.enteredNumber(number)
        return when {
            ',' in code -> "Ticket numbers cannot contain commas."
            code.isEmpty() -> "Enter a ticket number."
            code.length > 255 -> "Use at most 255 characters for a ticket number."
            book.tickets.values.any { it.key == code.lowercase() } ->
                "$code already exists."
            else -> null
        }
    }

    fun newTicket(book: TicketBook): Ticket? =
        if (!creating || problem(book) != null) null
        else Ticket(client.id, client.enteredNumber(number), title, description, id)
}

@Composable
internal fun ClientTickets(screen: WorkingTimeline, manager: ProjectManager, directory: TicketDirectory) {
    val day = screen.day ?: return
    val book = day.book
    val selected = directory.selected
    val creating = directory.creating
    val enabled = screen.editable && !manager.saving
    val problem = if (creating) directory.problem(book) else null
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        TextButton(enabled = !manager.saving, onClick = screen::backFromProjects) {
            Text(if (creating) "Cancel" else "Back")
        }
        Spacer(Modifier.weight(1f))
        if (creating) {
            Button(enabled = enabled && problem == null, onClick = { screen.saveTicket(false) }) { Text("Save ticket") }
        } else if (selected == null) {
            Button(enabled = enabled, onClick = { directory.creating = true }) { Text("Add ticket") }
        }
    }
    if (!screen.editable) StorageBar(screen)
    Text("${directory.client.name} tickets", style = MaterialTheme.typography.headlineSmall,
        maxLines = 1, overflow = TextOverflow.Ellipsis)
    Text("Shared across this client’s projects", style = MaterialTheme.typography.bodySmall)
    Spacer(Modifier.height(12.dp))
    if (creating || selected != null) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (selected == null) {
                OutlinedTextField(directory.number, { directory.number = it; directory.error = null },
                    enabled = enabled, singleLine = true, visualTransformation = uppercaseCode,
                    keyboardOptions = codeKeyboard, label = { Text("Ticket number") },
                    isError = directory.number.isNotEmpty() && problem != null,
                    modifier = Modifier.fillMaxWidth().testTag("newTicketNumber"))
                TicketPrefixHint(directory.client)
                if (directory.number.isNotEmpty() && problem != null) Text(problem, color = MaterialTheme.colorScheme.error)
                OutlinedTextField(directory.title, { directory.title = it }, enabled = enabled,
                    label = { Text("Title (optional)") }, modifier = Modifier.fillMaxWidth().testTag("newTicketTitle"))
                OutlinedTextField(directory.description, { directory.description = it }, enabled = enabled,
                    minLines = 3, label = { Text("Description (optional)") },
                    modifier = Modifier.fillMaxWidth().testTag("newTicketDescription"))
            } else {
                Text(selected.number, style = MaterialTheme.typography.titleLarge)
                if (selected.title.isNotBlank()) Text(selected.title, style = MaterialTheme.typography.titleMedium)
                if (selected.description.isNotBlank()) Text(selected.description)
                val restriction = if (book.tickets[selected.id] != selected) "Ticket changed. Reopen it to review."
                    else day.deletionProblem(selected)
                OutlinedButton(enabled = enabled && restriction == null, onClick = { screen.saveTicket(true) },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)) {
                    Text("Delete ticket")
                }
                if (restriction != null) Text(restriction)
            }
            directory.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        }
        return
    }
    OutlinedTextField(directory.query, { directory.query = it }, singleLine = true,
        label = { Text("Search number or title") }, modifier = Modifier.fillMaxWidth().testTag("directorySearch"))
    TicketPrefixHint(directory.client)
    val matches = remember(book, directory.client, directory.query) {
        val number = directory.client.enteredNumber(directory.query)
        book.search(directory.client.id, directory.query).sortedByDescending { it.number == number }
    }
    LazyColumn {
        if (matches.isEmpty()) item { Text("No tickets found", Modifier.padding(vertical = 16.dp)) }
        items(matches, key = { it.id.toString() }) { ticket ->
            ListItem(headlineContent = { Text(ticket.number) },
                supportingContent = { if (ticket.title.isNotBlank()) Text(ticket.title) },
                modifier = Modifier.clickable { directory.selected = ticket })
            HorizontalDivider()
        }
    }
}
