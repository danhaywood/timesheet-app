package com.danhaywood.timesheetapp

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption.ATOMIC_MOVE
import java.nio.file.StandardCopyOption.REPLACE_EXISTING
import java.util.Locale
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

// Only display lists use this order. Snapshots and sync keep catalogue positions.
internal fun List<Project>.displayOrder(favourites: Set<UUID>) = sortedWith(
    compareBy<Project> { !(it.active && it.id in favourites) }
        .thenBy { it.code.uppercase(Locale.ROOT) }
        .thenBy { it.code }
        .thenBy { it.id }
)

// The production file lives in noBackupFilesDir. A null file isolates preview and test sessions.
internal class ProjectFavourites(private val file: File? = null) {
    private var memory = emptySet<UUID>()

    companion object {
        // Serialise read-modify-write even across overlapping screen lifetimes.
        private val lock = Mutex()
    }

    private fun read(): Set<UUID> {
        val target = file ?: return memory
        if (Files.notExists(target.toPath())) return emptySet()
        return target.readLines().mapTo(mutableSetOf(), UUID::fromString)
    }

    suspend fun load() = withContext(Dispatchers.IO) { lock.withLock { read() } }

    suspend fun set(id: UUID, starred: Boolean) = withContext(Dispatchers.IO) {
        lock.withLock {
            val current = read()
            val next = if (starred) current + id else current - id
            if (file == null) memory = next
            else if (current != next) {
                val temp = File.createTempFile("stars", ".tmp", file.parentFile)
                try {
                    temp.writeText(next.joinToString("\n"))
                    Files.move(temp.toPath(), file.toPath(), ATOMIC_MOVE, REPLACE_EXISTING)
                } finally {
                    temp.delete()
                }
            }
            next
        }
    }
}

internal class FavouriteState(private val scope: CoroutineScope, private val store: ProjectFavourites) {
    var ids by mutableStateOf(emptySet<UUID>())
        private set
    var busy by mutableStateOf(false)
        private set
    var saving by mutableStateOf(false)
        private set
    var failure by mutableStateOf<String?>(null)
        private set
    var revealTop by mutableStateOf(false)
    private var retryAction: (() -> Unit)? = null

    init { update(null, false) }

    fun retry() = retryAction?.invoke()

    fun toggle(project: Project) {
        if (failure == null) update(project, project.id !in ids)
    }

    private fun update(project: Project?, starred: Boolean) {
        if (busy) return
        busy = true
        saving = project != null
        scope.launch {
            try {
                ids = if (project == null) store.load() else store.set(project.id, starred)
                if (project != null) revealTop = true
                failure = null
                retryAction = null
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                failure = if (project == null) "Couldn’t load favourites" else "Couldn’t save favourite for ${project.code}"
                retryAction = { update(project, starred) }
            } finally {
                saving = false
                busy = false
            }
        }
    }
}
