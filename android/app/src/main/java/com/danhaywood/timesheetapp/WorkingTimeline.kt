package com.danhaywood.timesheetapp

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.time.Clock
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first

internal enum class StorageStatus { Loading, Ready, Saving, ReadFailed, SaveFailed, Refreshed }

private data class Edit(val before: DaySnapshot, val next: List<Allocation>, val kind: EditKind,
    val changes: List<Ticket>)

/** Main-thread state retained for the activity lifetime. Only the store performs I/O. */
internal class WorkingTimeline(
    private val store: DayStore,
    private val scope: CoroutineScope,
    val connection: BackendConnection? = null,
    favouriteStore: ProjectFavourites = ProjectFavourites(),
    val zoomPreferences: android.content.SharedPreferences? = null,
    private val clock: () -> Clock = { Clock.systemDefaultZone() }
) {
    val favourites = FavouriteState(scope, favouriteStore)
    internal var gestureOwner: TimelineGestures? = null
    internal fun syncSafe(): Boolean {
        if (opening || !editable || !canNavigate || day?.editor != null) return false
        val g = gestureOwner ?: return true
        return !g.touching && !g.moving && g.selected == null && g.range == null && g.preview == null &&
            g.handover == null && g.choices.isEmpty() && g.boundaryOptions.isEmpty()
    }

    var viewport: TimelineZoom? = null
    var today by mutableStateOf(LocalDate.now(clock()))
        private set
    var date by mutableStateOf(today)
        private set
    var loadingDay = TimelineDay(emptyList(), emptyList(), favourites = favourites)
        private set
    var day by mutableStateOf<TimelineDay?>(null)
        private set
    var editorConflict by mutableStateOf(false)
        private set
    var status by mutableStateOf(StorageStatus.Loading)
        private set
    val editable get() = status == StorageStatus.Ready || status == StorageStatus.Refreshed
    var clients by mutableStateOf(emptyList<Client>())
        private set
    var manager by mutableStateOf<ProjectManager?>(null)
        private set
    var report by mutableStateOf<MonthlyReport?>(null)
        private set
    val canNavigate get() = pending == null && manager == null && report == null
    val canReport get() = editable && canNavigate && store is MonthlyStore
    val canManage get() = editable && canNavigate && store is ProjectStore

    private var pending by mutableStateOf<Edit?>(null)
    var pendingCount by mutableStateOf<Int?>(null)
        private set
    private var countObservation: Job? = null
    private var observation: Job? = null
    private var active = false

    fun refreshToday() {
        today = LocalDate.now(clock())
    }

    private fun observeCount() {
        val counts = store.pendingCount ?: return
        if (countObservation?.isActive == true) return
        countObservation = scope.launch {
            try {
                counts.collect { pendingCount = it }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                pendingCount = null
            }
        }
    }

    fun start() {
        active = true
        observeCount()
        refreshToday()
        if (pending == null && manager?.saving != true && status != StorageStatus.ReadFailed) observe()
    }

    fun stop() {
        active = false
        countObservation?.cancel()
        observation?.cancel()
    }

    fun select(target: LocalDate) {
        if (!canNavigate || date == target) return
        date = target
        connection?.preview?.takeIf { it.server }?.show(target)
        day?.let { loadingDay = TimelineDay(emptyList(), it.projects, ::submit, favourites = favourites) }
        day = null
        status = StorageStatus.Loading
        observe()
    }

    fun confirmAssociation() {
        if (store is RoomDayStore) connection?.associate(store) { editable && canNavigate && day?.editor == null }
    }

    val corrections = (store as? RoomDayStore)?.corrections

    fun refreshCatalogue() {
        if (store !is RoomDayStore) return
        connection?.refresh(store, ::syncSafe)
    }

    fun openTotals() {
        if (canReport) report = MonthlyReport(store as MonthlyStore) { YearMonth.now(clock()) }
    }

    fun closeTotals() {
        report = null
    }

    var reviewMessage by mutableStateOf<String?>(null)
    private var opening by mutableStateOf(false)

    fun reviewOutstanding(item: Outstanding?, key: String) {
        val db = connection?.coordinator?.db ?: return
        if (!syncSafe() || opening) return
        val code = key.substringAfter('/')
        val target = if (key.startsWith("entry/") && item != null)
            LocalDate.parse(item.value(key).getString("date")) else date
        opening = true
        scope.launch {
            try {
                fun valid(data: Dashboard) = if (item == null) key in data.discrepancies
                    else item in data.saves && key in item.parts
                check(valid(db.dashboard()) && canNavigate && day?.editor == null)
                select(target)
                androidx.compose.runtime.snapshotFlow { status }.first { it != StorageStatus.Loading }
                val current = checkNotNull(day)
                check(valid(db.dashboard()) && date == target && day === current && editable &&
                    canNavigate && current.editor == null && !connection.preview.server)
                when (key.substringBefore('/')) {
                    "entry" -> {
                        val entry = current.entries.single { it.id.toString() == code }
                        val expected = checkNotNull(item).value(key).apply { remove("dayBase"); remove("base") }
                        val actual = dayRecords(date.toString(),listOf(entry),emptyList(),current.book.tickets)
                        check(actual[key] == expected.toString())
                        current.editor = AllocationDraft(entry,current.entries)
                    }
                    "project" -> manager = ProjectManager(fromPalette = true).also { editor ->
                        editor.edit(current.projects.single { it.code == code })
                    }
                    "client" -> manager = ProjectManager().also { editor ->
                        editor.openClients()
                        editor.editClient(clients.single { it.code == code })
                    }
                    "ticket" -> {
                        val ticket = current.book.tickets.values.single { it.number == code }
                        val client = clients.single { it.id == ticket.clientId }
                        manager = ProjectManager().also { editor ->
                            editor.openClients()
                            editor.editClient(client)
                            editor.tickets = TicketDirectory(client).also { it.selected = ticket }
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                reviewMessage = "This item is unavailable or has changed. Reopen Local status to review."
            } finally {
                opening = false
            }
        }
    }

    fun openProjects() {
        if (canManage) manager = ProjectManager()
    }

    fun editPaletteProject(project: Project): Boolean {
        if (!canManage || day?.editor != null || day?.activeProjects?.contains(project) != true) return false
        manager = ProjectManager(fromPalette = true).also { it.edit(project) }
        return true
    }

    fun addClientProject() {
        val parent = manager ?: return
        if (!editable || parent.saving || parent.clientOriginal == null || parent.clientDraft == null) return
        manager = ProjectManager(parent = parent).also { it.edit(null) }
    }

    fun backFromProjects() {
        val editor = manager ?: return
        if (editor.saving || favourites.saving) return
        editor.error = null
        when {
            editor.tickets != null -> if (!checkNotNull(editor.tickets).back()) editor.tickets = null
            editor.parent != null -> manager = editor.parent
            editor.clientDraft != null -> editor.clientDraft = null
            editor.showClients -> editor.showClients = false
            editor.draft != null && !editor.fromPalette -> editor.change(null)
            else -> manager = null
        }
    }

    fun saveClient(remove: Boolean = false) {
        val editor = manager ?: return
        val draft = editor.clientDraft ?: return
        if (editor.saving || !editable) return
        val next = draft.normalised()
        editor.error = if (remove) null else next.problem(clients)?.let {
            CatalogueError(it, if (next.prefixTooLong) CatalogueField.TicketPrefix else CatalogueField.ClientName)
        }
        if (editor.error != null) return
        editor.deleting = remove
        saveCatalogue(editor) {
            val directory = store as ClientStore
            if (remove) directory.removeClient(checkNotNull(editor.clientOriginal))
            else directory.saveClient(editor.clientOriginal, next)
        }
    }

    fun saveProject() {
        val editor = manager ?: return
        val next = editor.draft?.normalised(editor.original) ?: return
        if (editor.saving || !editable) return
        editor.error = next.problem(checkNotNull(day).projects)
            ?: if (next.client == null || next.client !in clients)
                CatalogueError("Choose or add a client", CatalogueField.Client) else null
        if (editor.error != null) return
        saveCatalogue(editor) { (store as ProjectStore).saveProject(editor.original, next) }
    }

    fun saveTicket(remove: Boolean) {
        val editor = manager ?: return
        val directory = editor.tickets ?: return
        val client = editor.clientOriginal ?: return
        val timeline = day ?: return
        if (editor.saving || !editable) return
        val ticket = if (remove) directory.selected ?: return else directory.newTicket(timeline.book) ?: return
        if (remove && timeline.deletionProblem(ticket) != null) return
        // The project manager locks day navigation and activity writes until verification.
        val protectedIds = timeline.protectedTickets()
        directory.pending = ticket
        directory.error = null
        editor.deleting = remove
        saveCatalogue(editor) { (store as TicketStore).changeTicket(client, ticket, remove, protectedIds) }
    }

    private fun saveCatalogue(editor: ProjectManager, write: suspend () -> Unit) {
        observation?.cancel()
        editor.saving = true
        scope.launch {
            try {
                write()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                // The transaction may still have committed. Resolve it by UUID below.
            }
            verifyCatalogue(editor)
        }
    }

    private suspend fun verifyCatalogue(editor: ProjectManager) {
        // Keep the submitted draft locked through read failures and retries.
        val latest = try {
            store.observe(date).first { it.date == date }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            status = StorageStatus.ReadFailed
            return
        }
        if (latest != snapshot()) replace(latest) else status = StorageStatus.Ready
        editor.saving = false
        editor.tickets?.let { directory ->
            val ticket = checkNotNull(directory.pending)
            val current = latest.book.tickets[ticket.id]
            directory.pending = null
            if (current == (if (editor.deleting) null else ticket)) {
                directory.back()
                directory.query = ""
            } else {
                directory.error = if (editor.deleting) "Ticket could not be deleted. Reopen it to check current details."
                    else "Ticket could not be saved. Check the number and try again."
            }
            observe()
            return
        }
        val client = editor.clientDraft
        if (client != null) {
            val expected = if (editor.deleting) null else client.normalised()
            val actual = latest.clients.find { it.id == client.id }
            if (actual == expected) {
                editor.clientDraft = null
                editor.clientQuery = ""
                editor.draft?.let { project ->
                    if (editor.clientOriginal == null && actual != null) editor.selectClient(actual)
                    else if (project.client?.id == client.id) editor.change(project.copy(client = actual))
                }
            } else {
                editor.error = if (editor.deleting) CatalogueError("Cannot remove client. Check linked projects and tickets.", CatalogueField.RemoveClient)
                    else CatalogueError("Couldn’t save client. Retry or reopen to review changes.", CatalogueField.Form)
            }
            observe()
            return
        }
        val next = checkNotNull(editor.draft).normalised(editor.original)
        when (latest.projects.find { it.id == next.id }) {
            next -> {
                if (editor.parent != null || editor.fromPalette) manager = editor.parent else editor.change(null)
                editor.query = ""
                if (latest.projects.none { it.client == null }) editor.needsClient = false
            }
            editor.original -> editor.error = CatalogueError("Couldn’t save project. Try saving again.", CatalogueField.Form)
            else -> editor.error = CatalogueError("Project changed elsewhere. Cancel and reopen it to review.", CatalogueField.Form)
        }
        observe()
    }

    private fun snapshot() = day?.let { DaySnapshot(date, it.projects, it.entries, clients, it.book, it.context) }

    private fun observe() {
        observation?.cancel()
        if (!active) return
        val selected = date
        observation = scope.launch {
            try {
                store.observe(selected).collect { result ->
                    ensureActive()
                    if (result.date == date && pending == null) {
                        if (result != snapshot()) replace(result)
                        else if (status == StorageStatus.Loading) status = StorageStatus.Ready
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                ensureActive()
                status = StorageStatus.ReadFailed
            }
        }
    }

    private fun replace(result: DaySnapshot) {
        clients = result.clients
        val refreshed = day?.refreshed(result)
        if (refreshed != null) {
            day = refreshed
            status = StorageStatus.Ready
            return
        }
        editorConflict = day?.editor != null
        status = if (day == null) StorageStatus.Ready else StorageStatus.Refreshed
        day = TimelineDay(result.entries, result.projects, ::submit, result.book, result.context, favourites)
    }

    private fun submit(source: TimelineDay, next: List<Allocation>, kind: EditKind, changes: List<Ticket>): Boolean {
        if (!editable || source !== day || !canNavigate) return false
        write(Edit(checkNotNull(snapshot()), next, kind, changes))
        return true
    }

    private fun write(edit: Edit) {
        observation?.cancel()
        pending = edit
        status = StorageStatus.Saving
        scope.launch {
            try {
                if (edit.kind != EditKind.Change) store.restore(edit.before, edit.next)
                else store.saveWithTickets(edit.before, edit.next, edit.changes)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                reconcile(edit)
                return@launch
            }
            committed(edit)
        }
    }

    private fun committed(edit: Edit) {
        checkNotNull(day).publish(edit.next, edit.kind, edit.changes)
        pending = null
        editorConflict = false
        status = StorageStatus.Ready
        observe()
    }

    // Even a thrown write might have committed. Keep the date locked until a read resolves it.
    private suspend fun reconcile(edit: Edit) {
        val actual = try {
            store.observe(edit.before.date).first { it.date == edit.before.date }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            status = StorageStatus.ReadFailed
            return
        }
        when {
            actual.confirms(edit.before, edit.next, edit.changes) -> committed(edit)
            actual.sameRecords(edit.before) -> status = StorageStatus.SaveFailed
            else -> {
                pending = null
                replace(actual)
                observe()
            }
        }
    }

    fun retry() {
        if (active) observeCount()
        val edit = pending
        when (status) {
            StorageStatus.SaveFailed -> write(checkNotNull(edit))
            StorageStatus.ReadFailed -> {
                status = StorageStatus.Loading
                val editor = manager
                when {
                    editor?.saving == true -> scope.launch { verifyCatalogue(editor) }
                    edit != null -> scope.launch { reconcile(edit) }
                    else -> observe()
                }
            }
            else -> Unit
        }
    }

    fun discard() {
        if (status != StorageStatus.SaveFailed) return
        pending = null
        day?.editor = null
        status = StorageStatus.Ready
        observe()
    }
}
