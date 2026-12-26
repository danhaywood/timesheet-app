package com.danhaywood.timesheetapp

import androidx.compose.runtime.*
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.time.LocalDate
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

internal data class Binding(val origin: String, val ownerId: String)

internal interface ConnectionSettings {
    suspend fun read(): Binding?
    suspend fun write(binding: Binding?)
}

// Keep the pair outside Room and Android backup. Replace both fields in one rename.
internal class ConnectionFile(private val file: File) : ConnectionSettings {
    override suspend fun read(): Binding? = withContext(Dispatchers.IO) {
        if (Files.notExists(file.toPath())) return@withContext null
        val lines = file.readLines()
        require(lines.size == 2 && serveOrigin(lines[0]) == lines[0])
        Binding(lines[0], lines[1])
    }

    override suspend fun write(binding: Binding?) {
        withContext(Dispatchers.IO) {
            if (binding == null) {
                Files.deleteIfExists(file.toPath())
            } else {
                val temp = File.createTempFile("connection", ".tmp", file.parentFile)
                try {
                    temp.outputStream().use {
                        it.write((binding.origin + "\n" + binding.ownerId).toByteArray())
                        it.fd.sync()
                    }
                    Files.move(temp.toPath(), file.toPath(), StandardCopyOption.ATOMIC_MOVE,
                        StandardCopyOption.REPLACE_EXISTING)
                } finally {
                    temp.delete()
                }
            }
        }
    }
}

// All actions start on the timeline's main-thread scope, which survives rotation.
internal class BackendConnection(
    private val scope: CoroutineScope,
    private val settings: ConnectionSettings,
    private val ownerIds: suspend () -> List<String>,
    private val transport: MobileTransport = ServeTransport,
    val legacy: Boolean = false,
    private val today: () -> LocalDate = { LocalDate.now() }
) {
    val preview = WeekPreview(scope, ownerIds, transport)
    private val writes = Mutex()
    private var generation = 0
    private var job: Job? = null
    var address by mutableStateOf("")
        private set
    var bound by mutableStateOf(false)
        private set
    var checking by mutableStateOf(false)
        private set
    var updating by mutableStateOf(false)
        private set
    var message by mutableStateOf("Not checked")
        private set

    var candidate by mutableStateOf<CatalogueDownload?>(null)
        private set

    init { load() }

    private fun load() {
        updating = true
        scope.launch {
            try {
                val saved = settings.read()
                address = saved?.origin.orEmpty()
                preview.bind(saved)
                bound = saved != null
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                message = CheckFailure.Storage.message
            } finally {
                updating = false
            }
        }
    }

    fun edit(value: String) {
        if (bound || checking || updating) return
        candidate = null
        address = value
        message = "Not checked"
    }

    fun check() = verify(forSetup = false)

    fun checkSetup() = verify(forSetup = true)

    private fun verify(forSetup: Boolean) {
        if (checking || updating) return
        dismissRefresh()
        val origin = serveOrigin(address) ?: return
        candidate = null
        val current = ++generation
        val date = today()
        checking = true
        message = "Checking…"
        job = scope.launch {
            try {
                val saved = settings.read()
                check(saved == null || saved.origin == origin)
                val ids = ownerIds().toMutableSet()
                saved?.let { ids.add(it.ownerId) }
                val snapshot = if (forSetup) {
                    val policy = readMobileWeek(origin, ids, date, transport) { week ->
                        with(week.owner) {
                            require(recordsTimes)
                            WeekOwner(id, revision, name, active, incrementSeconds, wholeMinutes, recordsTimes)
                        }
                    }
                    downloadCatalogue(origin, policy, transport)
                } else null
                val owner = snapshot?.owner?.let { VerifiedOwner(it.id, it.name) }
                    ?: checkWeek(origin, ids, date, transport)
                writes.withLock {
                    if (generation != current) return@launch
                    settings.write(Binding(origin, owner.id))
                    if (generation != current) return@launch
                    address = origin
                    preview.bind(Binding(origin, owner.id))
                    candidate = snapshot
                    bound = true
                    message = "Last check succeeded · " + owner.name
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: CheckException) {
                if (generation == current) {
                    if (e.reason != CheckFailure.Network) preview.invalidate()
                    message = e.reason.message
                }
            } catch (_: Exception) {
                if (generation == current) message = CheckFailure.Storage.message
            } finally {
                if (generation == current) checking = false
            }
        }
    }

    fun confirm(database: TimesheetDatabase, installed: () -> Unit) {
        val snapshot = candidate ?: return
        if (checking || updating || !bound) return
        updating = true
        message = "Setting up this phone…"
        scope.launch {
            try {
                writes.withLock {
                    if (settings.read() != Binding(address, snapshot.owner.id)) {
                        candidate = null
                        message = "Connection changed. Choose Change server and check again."
                        return@launch
                    }
                    database.installAssociated(snapshot)
                }
                candidate = null
                message = "Last check succeeded · " + snapshot.owner.name
                installed()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                message = "Could not finish setup. Check local storage and retry. Existing work is protected."
            } finally {
                updating = false
            }
        }
    }

    var refreshStatus by mutableStateOf<RefreshStatus?>(null)
        private set

    fun dismissRefresh() {
        if (refreshStatus == RefreshStatus.Applying) return
        if (refreshStatus == RefreshStatus.Downloading) {
            generation++
            job?.cancel()
        }
        refreshStatus = null
    }

    fun refresh(store: RoomDayStore, safe: () -> Boolean) {
        if (updating || checking || preview.server || !safe() || refreshStatus == RefreshStatus.Downloading) return
        if (legacy || !bound) {
            refreshStatus = if (legacy) RefreshStatus.Legacy else RefreshStatus.Disconnected
            return
        }
        val current = ++generation
        val origin = address
        refreshStatus = RefreshStatus.Downloading
        job = scope.launch {
            try {
                val owner = store.installedOwner()
                val binding = Binding(origin, owner.id)
                require(settings.read() == binding && ownerIds() == listOf(owner.id))
                val snapshot = downloadCatalogue(origin, owner, transport)
                writes.withLock {
                    if (current != generation) return@launch
                    require(settings.read() == binding)
                    if (current != generation) return@launch
                    if (!safe() || preview.server) {
                        refreshStatus = RefreshStatus.Failed("Finish editing before refreshing.")
                        return@launch
                    }
                    // No further cancellation or binding changes once the transaction starts.
                    updating = true
                    refreshStatus = RefreshStatus.Applying
                    val sync = store.catalogueSync(transport) {
                        require(current == generation && bound && !preview.server && safe())
                        require(settings.read() == binding && ownerIds() == listOf(owner.id))
                    }
                    try {
                        val review = sync.exchange(snapshot,today())
                        refreshStatus = if (review != null) RefreshStatus.Review(review)
                            else RefreshStatus.Complete(sync.report)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        val reason = when (e) {
                            is CheckException -> e.reason.message
                            is IllegalArgumentException -> "Could not verify the sync response, binding or receipt."
                            else -> "Sync interrupted. Check storage and connection."
                        }
                        refreshStatus = RefreshStatus.Failed(reason + " Pending work is retained.", sync.report)
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (current == generation) refreshStatus = RefreshStatus.Failed(when (e) {
                    is CheckException -> e.reason.message
                    is IllegalArgumentException -> "Could not verify the catalogue or connection. Check your server and retry."
                    else -> "Could not save the catalogue. Check local storage and retry."
                })
            } finally {
                if (current == generation) updating = false
            }
        }
    }

    fun associate(store: RoomDayStore, safe: () -> Boolean) {
        val state = refreshStatus as? RefreshStatus.Review ?: return
        val review = state.review
        if (updating || checking || !bound || !safe() || preview.server) return
        if (review.plan.exceptions.isNotEmpty() && !state.acknowledged) return
        val identity = review.download.identity
        updating = true
        refreshStatus = RefreshStatus.Applying
        scope.launch {
            try {
                writes.withLock {
                    require(address == identity.origin && settings.read() == Binding(identity.origin, identity.ownerId))
                    require(safe() && !preview.server)
                    store.associate(review)
                }
                refreshStatus = RefreshStatus.Associated
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                refreshStatus = RefreshStatus.Failed("Could not confirm this review. Check the connection and local storage, then retry.")
            } finally {
                updating = false
            }
        }
    }

    fun disconnect() {
        if (updating) return
        dismissRefresh()
        candidate = null
        generation++
        preview.invalidate()
        job?.cancel()
        checking = false
        updating = true
        message = "Disconnecting…"
        scope.launch {
            try {
                writes.withLock { settings.write(null) }
                preview.bind(null)
                address = ""
                bound = false
                message = "Disconnected"
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                message = "Could not disconnect. Check device storage and retry."
            } finally {
                updating = false
            }
        }
    }
}
