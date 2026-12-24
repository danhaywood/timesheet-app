package com.danhaywood.timesheetapp

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp

internal sealed interface RefreshStatus {
    class Review(val review: AssociationReview) : RefreshStatus {
        var acknowledged by mutableStateOf(false)
    }
    object Associated : RefreshStatus
    object Downloading : RefreshStatus
    object Applying : RefreshStatus
    object Legacy : RefreshStatus
    object Disconnected : RefreshStatus
    data class Failed(val reason: String) : RefreshStatus
    data class Complete(val plan: CataloguePlan) : RefreshStatus
}

@Composable
internal fun CatalogueDialog(state: RefreshStatus, close: () -> Unit, connect: () -> Unit, retry: () -> Unit, confirm: () -> Unit) {
    val busy = state == RefreshStatus.Applying || state == RefreshStatus.Downloading
    AlertDialog(
        onDismissRequest = close,
        title = { Text(when (state) {
            is RefreshStatus.Review -> "Confirm catalogue"
            RefreshStatus.Associated -> "Catalogue associated"
            is RefreshStatus.Complete -> "Catalogue refreshed"
            else -> "Refresh catalogue"
        }) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()).semantics { liveRegion = LiveRegionMode.Polite },
                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
                when (state) {
                    is RefreshStatus.Review -> AssociationDetails(state)
                    RefreshStatus.Associated -> Text("Your local work is unchanged. Refresh again to download eligible changes.")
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
                is RefreshStatus.Review -> TextButton(onClick = confirm,
                    enabled = state.review.plan.exceptions.isEmpty() || state.acknowledged) { Text("Confirm association") }
                RefreshStatus.Disconnected -> TextButton(onClick = connect) { Text("Connection") }
                is RefreshStatus.Failed -> TextButton(onClick = retry) { Text("Retry") }
                RefreshStatus.Applying -> Unit
                RefreshStatus.Downloading -> TextButton(onClick = close) { Text("Cancel") }
                else -> TextButton(onClick = close) { Text("Done") }
            }
        },
        dismissButton = {
            if (state is RefreshStatus.Review) TextButton(onClick = close) { Text("Cancel") }
            if (state == RefreshStatus.Disconnected || state is RefreshStatus.Failed)
                TextButton(onClick = close) { Text("Close") }
        }
    )
}

@Composable
private fun AssociationDetails(state: RefreshStatus.Review) {
    val download = state.review.download
    val plan = state.review.plan
    Text(download.owner.name, style = MaterialTheme.typography.titleMedium)
    Text(download.identity.origin)
    Text("Check this is your intended server. This phone cannot verify the original address used during setup.")
    Text("Dataset " + download.identity.datasetId)
    Text("${plan.matches.size} matched · ${plan.additions.size} new · ${plan.exceptions.size} unresolved")
    Text("Confirming links matching records only. No changes will be uploaded.")
    if (plan.exceptions.isNotEmpty()) {
        for ((key, reason) in plan.exceptions) Text("${key.replaceFirst("/", " ")} · $reason")
        Row(Modifier.fillMaxWidth().toggleable(state.acknowledged, role = Role.Checkbox,
            onValueChange = { state.acknowledged = it }).heightIn(min = 48.dp),
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            Checkbox(state.acknowledged, onCheckedChange = null)
            Text("Keep unresolved items locally for later review")
        }
    }
}

@Composable
private fun Summary(plan: CataloguePlan) {
    if (plan.additions.isEmpty() && plan.updates.isEmpty() && plan.deferred.isEmpty()) {
        Text(if (plan.preserved.isEmpty()) "Catalogue already up to date" else "No server changes applied")
    } else Text("${plan.additions.size} added · ${plan.updates.size} updated · ${plan.deferred.size} deferred")
    if (plan.preserved.isNotEmpty()) Text("Local records preserved: ${plan.preserved.size}")
    for ((key, reason) in plan.deferred) Text("${key.replaceFirst("/", " ")} · $reason")
}
