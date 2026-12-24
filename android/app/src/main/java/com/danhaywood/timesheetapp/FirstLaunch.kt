package com.danhaywood.timesheetapp

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp

@Composable
internal fun FirstLaunch(modifier: Modifier, model: TimelineViewModel) {
    val state = model.setup
    var sample by rememberSaveable { mutableStateOf(false) }
    if (sample) {
        BackHandler { sample = false }
        Column(modifier.fillMaxSize()) {
            TextButton(onClick = { sample = false }) { Text("Back to setup") }
            DailyTimeline(Modifier.weight(1f))
        }
        return
    }
    val snapshot = state?.candidate
    BackHandler(state != null && (state.checking || state.updating || snapshot != null)) {
        if (state?.updating == false) state.disconnect()
    }
    Box(modifier.fillMaxSize().imePadding(), contentAlignment = Alignment.Center) {
        Column(Modifier.widthIn(max = 480.dp).fillMaxWidth()
            .verticalScroll(rememberScrollState()).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)) {
            val colors = MaterialTheme.colorScheme
            Text("Timesheet", style = MaterialTheme.typography.labelLarge, color = colors.primary)
            if (model.failed) {
                Text("Could not open local storage. Check available space and retry.")
                Button(onClick = model::load) { Text("Retry") }
                return@Column
            }
            if (state == null) {
                LinearProgressIndicator(Modifier.fillMaxWidth())
                return@Column
            }
            val busy = state.checking || state.updating
            Text(if (snapshot == null) "Set up this phone" else "Review catalogue",
                Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineMedium)
            if (snapshot == null) {
                Text("Sign in to Tailscale and enter your private server address. After setup you can work offline.")
                val origin = serveOrigin(state.address)
                val focus = LocalFocusManager.current
                OutlinedTextField(value = state.address, onValueChange = state::edit,
                    modifier = Modifier.fillMaxWidth(), singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                    readOnly = busy || state.bound, label = { Text("Serve address") },
                    isError = state.address.isNotEmpty() && origin == null,
                    supportingText = { Text("https://machine.tailnet.ts.net") })
                Text("Check reads this week and your catalogue. No edits are sent.",
                    style = MaterialTheme.typography.bodyMedium)
                Button(onClick = { focus.clearFocus(); state.checkSetup() },
                    enabled = origin != null && !busy, modifier = Modifier.fillMaxWidth()) {
                    Text("Check connection")
                }
            } else {
                Text(state.address, style = MaterialTheme.typography.bodyMedium)
                ElevatedCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(snapshot.owner.name, style = MaterialTheme.typography.titleLarge)
                        Text("Start and end times · ${snapshot.owner.incrementSeconds / 60} minutes")
                        HorizontalDivider()
                        for ((name, count) in listOf("Clients" to snapshot.clients.size,
                            "Projects" to snapshot.projects.size, "Tickets" to snapshot.tickets.size)) {
                            Row(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}) {
                                Text(name, Modifier.weight(1f))
                                Text(count.toString(), style = MaterialTheme.typography.titleMedium)
                            }
                        }
                    }
                }
                Text("Get started links this phone to the reviewed catalogue. Your local timeline starts empty. New bookings stay on this phone. You can view server bookings separately.")
                Button(onClick = model::confirm, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
                    Text("Get started")
                }
            }
            if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            if (state.message != "Not checked") Text(state.message,
                Modifier.semantics { liveRegion = LiveRegionMode.Polite })
            if (state.checking || state.bound || state.message == CheckFailure.Storage.message) {
                OutlinedButton(onClick = state::disconnect, enabled = !state.updating, modifier = Modifier.fillMaxWidth()) {
                    Text(if (state.checking) "Cancel" else "Change server")
                }
            }
            if (snapshot == null) TextButton(onClick = { sample = true }, enabled = !busy,
                modifier = Modifier.fillMaxWidth()) { Text("Try sample data") }
        }
    }
}
