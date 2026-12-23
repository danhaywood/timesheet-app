package com.danhaywood.timesheetapp

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.time.LocalDate

@Composable
internal fun TicketField(draft: AllocationDraft, day: TimelineDay, date: LocalDate, enabled: Boolean) {
    val client = draft.value.project.client
    val book = day.book
    val selected = draft.selected(book)
    val keyboard = LocalSoftwareKeyboardController.current
    val colors = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text("Tickets", Modifier.weight(1f), style = MaterialTheme.typography.labelLarge)
        if (client != null) {
            TextButton(enabled = enabled, onClick = {
                keyboard?.hide()
                draft.searching = true
            }) { Text("+ Add ticket") }
        }
    }
    if (client == null) {
        Text("Assign a client in Projects to add tickets.", style = MaterialTheme.typography.bodySmall)
    }
    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)) {
        for (ticket in selected) {
            val incompatible = ticket.clientId != client?.id
            val suffix = if (incompatible) ", other client" else ""
            Surface(
                color = if (incompatible) colors.errorContainer else colors.secondaryContainer,
                shape = MaterialTheme.shapes.medium
            ) {
                Row(Modifier.width(IntrinsicSize.Max), verticalAlignment = Alignment.CenterVertically) {
                    TextButton(
                        enabled = enabled && !incompatible,
                        modifier = Modifier.weight(1f).semantics {
                            contentDescription = "Ticket details for ${ticket.number}$suffix"
                        },
                        onClick = { keyboard?.hide(); draft.details = draft.review[ticket.id] ?: ticket }
                    ) {
                        Text(if (incompatible) "${ticket.number} · Other client" else ticket.number)
                    }
                    IconButton(enabled = enabled, onClick = { draft.detach(ticket) },
                        modifier = Modifier.semantics { contentDescription = "Remove ticket ${ticket.number}$suffix" }) {
                        Text("×", style = MaterialTheme.typography.titleLarge)
                    }
                }
            }
        }
    }
    if (selected.any { it.clientId != client?.id }) {
        Text("Remove tickets from the other client or change project to save.",
            Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            color = colors.error, style = MaterialTheme.typography.bodySmall)
    }
    if (draft.review.isEmpty()) draft.ticketWarning?.let {
        Text(it, Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            color = colors.error, style = MaterialTheme.typography.bodySmall)
    }
    for (pending in draft.review.values) {
        Text("Open ${pending.number} to review conflicting details before saving.",
            color = colors.error, style = MaterialTheme.typography.bodySmall)
    }
    if (client == null) return
    val recent = book.recent(draft.value, date, day.entries)
    if (recent.isNotEmpty()) {
        Text("Recent · ${client.name}", style = MaterialTheme.typography.labelSmall,
            color = colors.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            for (ticket in recent) {
                SuggestionChip(onClick = { draft.attach(ticket) }, enabled = enabled,
                    label = { Text(ticket.number) },
                    modifier = Modifier.semantics { contentDescription = "Add recent ticket ${ticket.number}" })
            }
        }
    }
    if (enabled && draft.searching) TicketSearch(draft, client, book)
    if (enabled) draft.details?.let { TicketDetails(draft, client, it, book.tickets[it.id]) }
}

@Composable
internal fun TicketPrefixHint(client: Client) {
    client.ticketPrefix?.let { prefix ->
        Text("Default prefix $prefix · Enter 001 for ${client.enteredNumber("001")}",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun TicketSearch(draft: AllocationDraft, client: Client, book: TicketBook) {
    fun close() {
        draft.searching = false
        draft.query = ""
    }
    val number = client.enteredNumber(draft.query)
    val selected = draft.selected(book).filter { it.clientId == client.id }
    val matches = (book.search(client.id, draft.query) + selected.filter {
        it.id !in book.tickets && (number.lowercase() in it.key || it.title.contains(draft.query.trim(), ignoreCase = true))
    }).sortedWith(compareByDescending<Ticket> { it.number == number }.thenBy { it.key })
    val unavailable = book.tickets.values.any { it.clientId != client.id && it.number == number }
    val canCreate = !unavailable && ',' !in number && number.length in 1..255 && (matches + selected).none { it.key == number.lowercase() }
    AlertDialog(
        onDismissRequest = ::close,
        title = { Text("Tickets · ${client.name}") },
        text = {
            Column {
                OutlinedTextField(draft.query, { draft.query = it },
                    visualTransformation = uppercaseCode, keyboardOptions = codeKeyboard,
                    isError = unavailable || ',' in number || number.length > 255,
                    label = { Text("Number or title") }, singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("ticketQuery"))
                TicketPrefixHint(client)
                if (unavailable || ',' in number) {
                    Text("Choose another number without commas.", color = MaterialTheme.colorScheme.error)
                } else if (number.length > 255) {
                    Text("Use at most 255 characters for a ticket number.", color = MaterialTheme.colorScheme.error)
                }
                LazyColumn(Modifier.fillMaxWidth().weight(1f, fill = false)) {
                    if (canCreate) item {
                        TextButton(onClick = { draft.create(book) },
                            modifier = Modifier.fillMaxWidth().testTag("createTicket")) {
                            Text("Create “$number”")
                        }
                    }
                    items(matches, key = { it.id.toString() }) { ticket ->
                        val attached = selected.any { it.id == ticket.id }
                        TextButton(enabled = !attached, onClick = { draft.attach(ticket) },
                            modifier = Modifier.fillMaxWidth().testTag("pick-${ticket.number}")) {
                            Column(Modifier.fillMaxWidth()) {
                                Text(ticket.number + if (attached) " · Added" else "", fontWeight = FontWeight.Bold)
                                if (ticket.title.isNotBlank()) Text(ticket.title)
                            }
                        }
                    }
                    if (matches.isEmpty() && number.isEmpty() && selected.isEmpty()) item {
                        Text("Enter a ticket number to create it.", Modifier.padding(top = 12.dp))
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = ::close) { Text("Done (${selected.size})") } }
    )
}

@Composable
private fun TicketDetails(draft: AllocationDraft, client: Client, ticket: Ticket, saved: Ticket?) {
    val conflicting = ticket.id in draft.review
    fun close() { draft.details = null }
    AlertDialog(
        onDismissRequest = ::close,
        title = { Text(ticket.number) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (conflicting && saved != null) {
                    Text("Saved elsewhere: ${saved.title} · ${saved.description}")
                    Text("Review your draft below. Apply replaces the shared details on Save.")
                }
                Text("Shared across ${client.name} activities when you save this activity.")
                OutlinedTextField(ticket.title, { draft.details = ticket.copy(title = it, nullTitle = false) },
                    label = { Text("Ticket title") }, singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("ticketTitle"))
                OutlinedTextField(ticket.description, { draft.details = ticket.copy(description = it, nullDescription = false) },
                    label = { Text("Ticket description") }, maxLines = 4,
                    modifier = Modifier.fillMaxWidth().testTag("ticketDescription"))
            }
        },
        confirmButton = { TextButton(onClick = { draft.stage(ticket) }) { Text("Apply") } },
        dismissButton = {
            if (conflicting) TextButton(onClick = { draft.finishReview(ticket.id) }) { Text("Use saved") }
            else TextButton(onClick = ::close) { Text("Cancel") }
        }
    )
}
