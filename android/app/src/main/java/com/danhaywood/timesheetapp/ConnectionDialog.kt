package com.danhaywood.timesheetapp

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp

@Composable
internal fun ConnectionDialog(state: BackendConnection, back: () -> Unit) {
    AlertDialog(
        onDismissRequest = back,
        title = { Text("Connection") },
        text = {
            val origin = serveOrigin(state.address)
            val invalid = origin == null && state.address.isNotEmpty()
            val focus = LocalFocusManager.current
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (state.legacy) Text("Existing offline installation · No shared catalogue baseline")
                Text(if (state.bound) "Disconnect to change the server. Your local work stays on this phone."
                    else "Sign in to Tailscale, then paste the private HTTPS address from Tailscale Serve.")
                OutlinedTextField(
                    value = state.address,
                    onValueChange = state::edit,
                    label = { Text("Serve address") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                    readOnly = state.bound || state.checking || state.updating,
                    singleLine = true,
                    isError = invalid,
                    supportingText = {
                        if (invalid) Text("Use https://machine.tailnet.ts.net without a path or login.")
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                if (origin != null) Text("Read this week from $origin/graphql without saving it or sending edits.",
                    style = MaterialTheme.typography.bodySmall)
                if (state.checking || state.updating) LinearProgressIndicator(Modifier.fillMaxWidth())
                Text(state.message, Modifier.semantics { liveRegion = LiveRegionMode.Polite })
                Button(
                    onClick = { focus.clearFocus(); state.check() },
                    enabled = origin != null && !state.checking && !state.updating,
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Check connection") }
                TextButton(onClick = state::disconnect, enabled = !state.updating) {
                    Text("Disconnect")
                }
            }
        },
        confirmButton = { TextButton(onClick = back) { Text("Back") } }
    )
}
