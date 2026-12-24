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
        address = value
        message = "Not checked"
    }

    fun check() {
        if (checking || updating) return
        val origin = serveOrigin(address) ?: return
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
                val owner = checkWeek(origin, ids, date, transport)
                writes.withLock {
                    if (generation != current) return@launch
                    settings.write(Binding(origin, owner.id))
                    if (generation != current) return@launch
                    address = origin
                    preview.bind(Binding(origin, owner.id))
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

    fun disconnect() {
        if (updating) return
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
