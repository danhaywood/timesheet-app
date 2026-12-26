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
    data class Failed(val reason: String, val report: SyncReport? = null) : RefreshStatus
    data class Complete(val report: SyncReport) : RefreshStatus
}

@Composable
internal fun CatalogueDialog(state: RefreshStatus, close: () -> Unit, connect: () -> Unit, retry: () -> Unit, confirm: () -> Unit) {
    val busy = state == RefreshStatus.Applying || state == RefreshStatus.Downloading
    AlertDialog(
        onDismissRequest = close,
        title = { Text(when (state) {
            is RefreshStatus.Review -> "Confirm catalogue"
            RefreshStatus.Associated -> "Catalogue associated"
            is RefreshStatus.Complete -> "Sync results"
            else -> "Sync"
        }) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()).semantics { liveRegion = LiveRegionMode.Polite },
                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
                when (state) {
                    is RefreshStatus.Review -> AssociationDetails(state)
                    RefreshStatus.Associated -> Text("Your local work is unchanged. Use Sync again to exchange eligible catalogue changes.")
                    RefreshStatus.Downloading -> Text("Downloading catalogue…")
                    RefreshStatus.Applying -> Text("Syncing catalogue and activities…")
                    RefreshStatus.Legacy -> Text("This installation has no shared catalogue baseline. You can keep working offline.")
                    RefreshStatus.Disconnected -> Text("Check your connection before refreshing the catalogue.")
                    is RefreshStatus.Failed -> {
                        Text(state.reason)
                        state.report?.let { Summary(it, partial = true) }
                    }
                    is RefreshStatus.Complete -> Summary(state.report)
                }
            }
        },
        confirmButton = {
            when (state) {
                is RefreshStatus.Review -> TextButton(onClick = confirm,
                    enabled = !state.review.recoveryBlocked && (state.review.plan.exceptions.isEmpty() || state.acknowledged)) { Text("Confirm association") }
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
    if (state.review.recoveryBlocked) Text(CheckFailure.History.message)
    else if (plan.decision == timesheet.shared.CatalogueDecision.REVIEW)
        Text("Server history changed. Confirm the recovered catalogue only after checking the restore. Uncertain uploads stay blocked.")
    else Text("Check this is your intended server. This phone cannot verify the original address used during setup.")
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
private fun Summary(report: SyncReport, partial: Boolean = false) {
    Text("Catalogue sync", style = MaterialTheme.typography.titleMedium)
    Outcomes(report,partial && report.activities == null,"Catalogue already up to date")
    report.activities?.let { activity ->
        Text(activity.status, style = MaterialTheme.typography.titleMedium)
        if (activity.status.startsWith("Activities") || activity.report.changed.isNotEmpty() || activity.report.held.isNotEmpty())
            Outcomes(activity.report,partial,"No activity changes","Activity details")
        if (activity.warnings.isNotEmpty()) {
            var show by remember { mutableStateOf(false) }
            TextButton(onClick = { show = !show }) { Text("Reporting warnings (${activity.warnings.size})") }
            if (show) for (warning in activity.warnings) Text(warning)
        }
    }
}

@Composable
private fun Outcomes(report: SyncReport, partial: Boolean, unchanged: String, label: String = "Details") {
    val corrections = report.corrections
    val merges = report.merges - corrections
    val uploaded = report.uploads - merges - corrections
    val downloaded = report.downloads - merges - corrections - uploaded
    if (!partial && report.changed.isEmpty() && report.held.isEmpty()) Text(unchanged)
    else {
        Text("${uploaded.size} uploaded · ${downloaded.size} downloaded")
        if (merges.isNotEmpty()) Text("${merges.size} merged")
        if (corrections.isNotEmpty()) Text("${corrections.size} web corrections · See Local status for history")
        if (report.held.isNotEmpty()) Text("${report.held.size} unresolved")
        var details by remember { mutableStateOf(false) }
        if (report.changed.isNotEmpty() || report.held.isNotEmpty()) {
            TextButton(onClick = { details = !details }) { Text(if (details) "Hide details" else label) }
            if (details) {
                for ((key,reason) in report.held) Text(key.replaceFirst("/", " ") + " · " + reason)
                for ((label,keys) in listOf("Web correction" to corrections, "Merged" to merges,
                    "Uploaded" to uploaded, "Downloaded" to downloaded)) {
                    for (key in keys) Text(key.replaceFirst("/", " ") + " · " + label)
                }
            }
        }
    }
}
