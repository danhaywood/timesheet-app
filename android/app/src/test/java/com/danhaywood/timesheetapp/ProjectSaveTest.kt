package com.danhaywood.timesheetapp

import java.time.LocalDate
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.flow
import org.junit.Assert.*
import org.junit.Test

class ProjectSaveTest {
    @Test fun retryReconcilesCommittedProject() = verifyRecovery(true)
    @Test fun retryKeepsRejectedDraft() = verifyRecovery(false)

    @Test fun creatingAProjectFromThePickerKeepsBothParentDrafts() {
        val client = Client(name = "DSP")
        var projects = emptyList<Project>()
        var fail = true
        val store = object : DayStore, ProjectStore {
            override fun observe(date: LocalDate) = flow {
                emit(DaySnapshot(date, projects, emptyList(), listOf(client)))
            }
            override suspend fun save(before: DaySnapshot, next: List<Allocation>) = error("Unexpected edit")
            override suspend fun saveProject(before: Project?, next: Project) {
                check(!fail)
                projects = projects + next
            }
        }
        val screen = WorkingTimeline(store, CoroutineScope(Dispatchers.Unconfined))
        screen.start()
        screen.openProjects()
        val parent = screen.manager!!
        parent.edit(null)
        val outer = parent.draft!!.copy(code = "OUTER", description = "Keep")
        parent.change(outer)
        parent.openClients()
        parent.editClient(client)
        val renamed = client.copy(name = "Draft name")
        parent.clientDraft = renamed
        screen.addClientProject()
        val child = screen.manager!!
        child.change(child.draft!!.copy(code = "NEW"))
        screen.saveProject()
        assertNotNull(child.error)
        screen.stop()
        screen.start()
        assertSame(child, screen.manager)
        assertEquals("NEW", child.draft!!.code)
        fail = false
        screen.saveProject()
        assertEquals(client, projects.single().client)
        assertSame(parent, screen.manager)
        assertEquals(renamed, parent.clientDraft)
        screen.backFromProjects()
        screen.backFromProjects()
        assertEquals(outer, parent.draft)
        assertFalse(parent.showClients)
    }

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
