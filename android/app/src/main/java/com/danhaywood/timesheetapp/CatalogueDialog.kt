package com.danhaywood.timesheetapp

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp

internal sealed interface RefreshStatus {
    object Downloading : RefreshStatus
    object Applying : RefreshStatus
    object Legacy : RefreshStatus
    object Disconnected : RefreshStatus
    data class Failed(val reason: String) : RefreshStatus
    data class Complete(val plan: CataloguePlan) : RefreshStatus
}

@Composable
internal fun CatalogueDialog(state: RefreshStatus, close: () -> Unit, connect: () -> Unit, retry: () -> Unit) {
    val busy = state == RefreshStatus.Applying || state == RefreshStatus.Downloading
    AlertDialog(
        onDismissRequest = close,
        title = { Text(if (state is RefreshStatus.Complete) "Catalogue refreshed" else "Refresh catalogue") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()).semantics { liveRegion = LiveRegionMode.Polite },
                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
                when (state) {
                    RefreshStatus.Downloading -> Text("Downloading catalogue…")
                    RefreshStatus.Applying -> Text("Saving catalogue…")
                    RefreshStatus.Legacy -> Text("This installation has no shared catalogue baseline. You can keep working offline.")
                    RefreshStatus.Disconnected -> Text("Check your connection before refreshing the catalogue.")
                    is RefreshStatus.Failed -> Text(state.reason)
                    is RefreshStatus.Complete -> Summary(state.plan)
                }
            }
        },
        confirmButton = {
            when (state) {
                RefreshStatus.Disconnected -> TextButton(onClick = connect) { Text("Connection") }
                is RefreshStatus.Failed -> TextButton(onClick = retry) { Text("Retry") }
                RefreshStatus.Applying -> Unit
                RefreshStatus.Downloading -> TextButton(onClick = close) { Text("Cancel") }
                else -> TextButton(onClick = close) { Text("Done") }
            }
        },
        dismissButton = {
            if (state == RefreshStatus.Disconnected || state is RefreshStatus.Failed)
                TextButton(onClick = close) { Text("Close") }
        }
    )
}

@Composable
private fun Summary(plan: CataloguePlan) {
    if (plan.additions.isEmpty() && plan.updates.isEmpty() && plan.deferred.isEmpty()) {
        Text(if (plan.preserved.isEmpty()) "Catalogue already up to date" else "No server changes applied")
    } else Text("${plan.additions.size} added · ${plan.updates.size} updated · ${plan.deferred.size} deferred")
    if (plan.preserved.isNotEmpty()) Text("Local records preserved: ${plan.preserved.size}")
    for ((key, reason) in plan.deferred) Text("${key.replaceFirst("/", " ")} · $reason")
}
