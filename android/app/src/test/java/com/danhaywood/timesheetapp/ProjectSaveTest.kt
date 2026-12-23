package com.danhaywood.timesheetapp

import java.time.LocalDate
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.flow
import org.junit.Assert.*
import org.junit.Test

class ProjectSaveTest {
    @Test fun retryReconcilesCommittedProject() = verifyRecovery(true)
    @Test fun retryKeepsRejectedDraft() = verifyRecovery(false)

    private fun verifyRecovery(commit: Boolean) {
        val client = Client(name = "DSP")
        var projects = Project.entries
        var unreadable = false
        var writes = 0
        val store = object : DayStore, ProjectStore {
            override fun observe(date: LocalDate) = flow {
                check(!unreadable)
                emit(DaySnapshot(date, projects, emptyList(), listOf(client)))
            }
            override suspend fun save(before: DaySnapshot, next: List<Allocation>) = error("Unexpected edit")
            override suspend fun saveProject(before: Project?, next: Project) {
                writes++
                unreadable = true
                if (commit) projects = projects + next
                else error("Rollback")
            }
        }
        val screen = WorkingTimeline(store, CoroutineScope(Dispatchers.Unconfined))
        screen.start()
        screen.openProjects()
        val editor = screen.manager!!
        editor.edit(null)
        val draft = editor.draft!!.copy(code = "Borealis", client = client)
        editor.change(draft)
        screen.saveProject()
        assertEquals(StorageStatus.ReadFailed, screen.status)
        editor.change(null)
        screen.backFromProjects()
        screen.saveProject()
        assertEquals(draft, editor.draft)
        unreadable = false
        screen.retry()
        assertEquals(StorageStatus.Ready, screen.status)
        assertFalse(editor.saving)
        assertEquals(1, writes)
        if (commit) {
            assertNull(editor.draft)
            assertEquals(Project.entries + draft.normalised(), screen.day!!.projects)
        } else {
            assertEquals(draft, editor.draft)
            assertNotNull(editor.error)
            screen.backFromProjects()
            assertNull(editor.draft)
        }
    }
}
