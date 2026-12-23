package com.danhaywood.timesheetapp

import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.danhaywood.timesheetapp.ui.theme.TimesheetAppTheme
import java.time.LocalDate
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class WorkingTimelineUiTest {
    @get:Rule val compose = createComposeRule()

    @Test fun pendingCountIsSeparateFromSavingAndFollowsTheStoreAcrossDates() {
        val counts = kotlinx.coroutines.flow.MutableStateFlow(0)
        val store = object : DayStore {
            override val pendingCount = counts
            override fun observe(date: LocalDate) = flowOf(DaySnapshot(date, Project.entries, emptyList()))
            override suspend fun save(before: DaySnapshot, next: List<Allocation>) = error("Unexpected write")
        }
        val screen = WorkingTimeline(store, CoroutineScope(Dispatchers.Main.immediate))
        compose.runOnUiThread { screen.start() }
        compose.setContent { TimesheetAppTheme { WorkingDay(Modifier, screen) } }
        compose.onNodeWithText("0 edits pending sync").assertIsDisplayed()
        compose.runOnIdle { counts.value = 1 }
        compose.onNodeWithContentDescription("Next day").performClick()
        compose.onNodeWithText("1 edit pending sync").assertIsDisplayed()
        compose.onNodeWithText("Saved on this device only").assertIsDisplayed()
        compose.runOnIdle { screen.stop() }
        counts.value = 2
        compose.runOnIdle { screen.start() }
        compose.onNodeWithText("2 edits pending sync").assertIsDisplayed()
        compose.runOnIdle { screen.stop() }
    }

    @Test fun recoverSaveAndKeepViewAcrossDates() {
        val blocked = CompletableDeferred<Unit>()
        var writes = 0
        val store = object : DayStore {
            val entries = mutableMapOf<LocalDate, List<Allocation>>()
            override fun observe(date: LocalDate) =
                flowOf(DaySnapshot(date, Project.entries, entries[date].orEmpty()))

            override suspend fun save(before: DaySnapshot, next: List<Allocation>) {
                writes++
                blocked.await()
                check(writes > 1)
                entries[before.date] = next
            }
        }
        val scope = CoroutineScope(Dispatchers.Main.immediate)
        val settings = object : ConnectionSettings {
            override suspend fun read(): Binding? = null
            override suspend fun write(binding: Binding?) = error("Unexpected settings write")
        }
        val screen = WorkingTimeline(store, scope, BackendConnection(scope, settings, { emptyList() }))
        compose.runOnUiThread { screen.start() }
        compose.setContent { TimesheetAppTheme { WorkingDay(Modifier, screen) } }
        fun button(name: String) = compose.onNodeWithContentDescription(name)
        fun text(value: String) = compose.onNodeWithText(value)
        fun seven() = text("07:00").fetchSemanticsNode().boundsInRoot.center.y
        val pager = button("Next day").fetchSemanticsNode().boundsInRoot
        val slider = button("Timeline zoom").fetchSemanticsNode().boundsInRoot
        assertEquals(pager.center.y, slider.center.y, 1f)
        assertTrue(pager.right <= slider.left)
        repeat(2) { button("Zoom in").performClick() }
        val top = seven()
        compose.onRoot().performTouchInput { click(Offset(center.x, top + 20)) }
        text("ALPHA").performClick()
        text("Saving…").assertIsDisplayed()
        text("Server").assertDoesNotExist()
        button("Previous day").assertIsNotEnabled()
        compose.runOnIdle { blocked.complete(Unit) }
        text("Couldn’t save edit").assertIsDisplayed()
        text("Server").assertDoesNotExist()
        button("Next day").assertIsNotEnabled()
        text("Retry").performClick()
        text("Server").assertIsEnabled()
        button("ALPHA, 07:00–07:15").assertIsDisplayed()
        compose.onNodeWithContentDescription("Undo").assertIsEnabled()
        button("Next day").performClick()
        button("ALPHA, 07:00–07:15").assertDoesNotExist()
        compose.onNodeWithContentDescription("Undo").assertIsNotEnabled()
        text("150%").assertIsDisplayed()
        assertEquals(top, seven(), 1f)
        text("Today").performClick()
        button("ALPHA, 07:00–07:15").assertIsDisplayed()
        assertEquals(2, writes)
    }

    @Test fun minimumZoomSurvivesPagingAndRestoresDefault() {
        val store = object : DayStore {
            override fun observe(date: LocalDate) = flowOf(DaySnapshot(date, Project.entries, emptyList()))
            override suspend fun save(before: DaySnapshot, next: List<Allocation>) = error("Unexpected edit")
        }
        val screen = WorkingTimeline(store, CoroutineScope(Dispatchers.Main.immediate))
        compose.runOnUiThread { screen.start() }
        compose.setContent { TimesheetAppTheme { WorkingDay(Modifier, screen) } }
        repeat(3) { compose.onNodeWithContentDescription("Zoom out").performClick() }
        compose.onNodeWithContentDescription("Next day").performClick()
        compose.onNodeWithText("25%").assertIsDisplayed()
        compose.onNodeWithContentDescription("Reset zoom").performClick()
        compose.onNodeWithText("100%").assertIsDisplayed()
    }

    @Test fun retryKeepsDraftAndLoadingKeepsEndOfDayVisible() {
        var failRead = false
        var wait: CompletableDeferred<Unit>? = null
        val store = object : DayStore {
            var entries = listOf(Allocation(Project.Alpha, 420, 450))
            override fun observe(date: LocalDate) = flow {
                check(!failRead)
                wait?.await()
                emit(DaySnapshot(date, Project.entries, entries))
            }

            override suspend fun save(before: DaySnapshot, next: List<Allocation>) {
                entries = next
            }
        }
        val screen = WorkingTimeline(store, CoroutineScope(Dispatchers.Main.immediate))
        compose.runOnUiThread { screen.start() }
        compose.setContent { TimesheetAppTheme { WorkingDay(Modifier, screen) } }
        compose.onNodeWithContentDescription("ALPHA, 07:00–07:30").performClick()
        compose.onNodeWithTag("description").performScrollTo().performTextInput("Draft")
        compose.runOnIdle {
            screen.stop()
            failRead = true
            screen.start()
        }
        compose.onNodeWithText("Save").assertIsNotEnabled()
        compose.onNodeWithText("Delete").assertIsNotEnabled()
        failRead = false
        compose.onAllNodesWithText("Retry").filterToOne(hasAnyAncestor(isDialog())).performClick()
        compose.onNodeWithText("Save").performClick()
        compose.onNodeWithContentDescription("ALPHA, 07:00–07:30, Draft").assertIsDisplayed()
        val end = compose.onNodeWithText("24:00")
        end.performScrollTo()
        val before = end.fetchSemanticsNode().boundsInRoot.center.y
        wait = CompletableDeferred()
        compose.onNodeWithContentDescription("Next day").performClick()
        compose.onNodeWithText("Loading…").assertIsDisplayed()
        compose.runOnIdle { wait!!.complete(Unit) }
        compose.onNodeWithText("Saved on this device only").assertIsDisplayed()
        end.assertIsDisplayed()
        assertEquals(before, end.fetchSemanticsNode().boundsInRoot.center.y, 1f)
    }
}
