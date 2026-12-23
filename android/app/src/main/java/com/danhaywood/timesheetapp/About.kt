package com.danhaywood.timesheetapp

import android.content.pm.PackageManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import java.io.File
import java.io.IOException
import java.security.MessageDigest
import java.text.DateFormat
import java.util.Date
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// Trial builds can share a version code. Match the installed base APK to a local build.
private fun apkId(path: String): String {
    val digest = MessageDigest.getInstance("SHA-256")
    File(path).inputStream().use { stream ->
        val buffer = ByteArray(64 * 1024)
        while (true) {
            val count = stream.read(buffer)
            if (count < 0) break
            digest.update(buffer, 0, count)
        }
    }
    return digest.digest().toHexString(0, 6)
}

@Composable
internal fun AboutButton(connection: BackendConnection?, enabled: Boolean) {
    var open by rememberSaveable { mutableStateOf(false) }
    IconButton(onClick = { open = true }, enabled = enabled) {
        Icon(painterResource(R.drawable.ic_info), "About")
    }
    if (open) AboutDialog(connection) { open = false }
}

@Composable
internal fun AboutDialog(connection: BackendConnection?, close: () -> Unit) {
    var showConnection by rememberSaveable { mutableStateOf(false) }
    if (showConnection && connection != null) {
        ConnectionDialog(connection) { showConnection = false }
        return
    }

    val context = LocalContext.current
    val installed = remember(context) {
        val info = context.packageManager.getPackageInfo(context.packageName, PackageManager.PackageInfoFlags.of(0))
        DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(info.lastUpdateTime))
    }
    val path = context.applicationInfo.sourceDir
    val id by produceState("Checking…", path) {
        value = withContext(Dispatchers.IO) {
            try {
                apkId(path)
            } catch (_: IOException) {
                "Unavailable"
            }
        }
    }
    AlertDialog(
        onDismissRequest = close,
        title = { Text("About ${stringResource(R.string.app_name)}") },
        text = {
            SelectionContainer {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Version ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                        style = MaterialTheme.typography.titleLarge)
                    Text("Build type · ${BuildConfig.BUILD_TYPE}")
                    Text("Installed · $installed")
                    Text("APK ID · $id")
                }
            }
        },
        dismissButton = {
            if (connection != null) TextButton(onClick = { showConnection = true }) { Text("Connection") }
        },
        confirmButton = { TextButton(onClick = close) { Text("Close") } }
    )
}
