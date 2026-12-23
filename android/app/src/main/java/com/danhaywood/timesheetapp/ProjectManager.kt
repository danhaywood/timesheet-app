package com.danhaywood.timesheetapp

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.util.UUID

/** Retained alongside the working day so recreation keeps drafts and in-flight writes. */
internal class ProjectManager(
    val fromPalette: Boolean = false,
    val parent: ProjectManager? = null
) {
    var tickets by mutableStateOf<TicketDirectory?>(null)
    var showClients by mutableStateOf(false)
    var needsClient by mutableStateOf(false)
    var clientQuery by mutableStateOf("")
    var prefixEdited = false
    var clientOriginal: Client? = null
    var clientDraft by mutableStateOf<Client?>(null)
    var deleting = false

    fun openClients() {
        showClients = true
        clientQuery = ""
        error = null
    }

    fun editClient(client: Client?) {
        prefixEdited = false
        clientOriginal = client
        clientDraft = client ?: Client(name = clientQuery.displayName(), code = "")
        error = null
    }

    fun selectClient(client: Client) {
        change(checkNotNull(draft).copy(client = client))
        showClients = false
    }

    var query by mutableStateOf("")
    var original: Project? = null
        private set
    var draft by mutableStateOf<Project?>(null)
        private set
    var saving by mutableStateOf(false)
    var error by mutableStateOf<CatalogueError?>(null)

    fun edit(project: Project?) {
        if (saving) return
        original = project
        change(project ?: Project(UUID.randomUUID(), "", Project.Alpha.argb, client = parent?.clientOriginal))
    }

    fun change(project: Project?) {
        if (saving) return
        draft = project
        error = null
    }
}
