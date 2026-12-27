package com.danhaywood.timesheetapp

import androidx.compose.foundation.layout.width
import androidx.compose.ui.unit.dp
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

    @Test fun workingScaleSurvivesNewViewportAndResetWithoutChangingSample() {
        val context = androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().targetContext
        val prefs = context.getSharedPreferences("zoom-test", 0)
        prefs.edit().clear().apply()
        fun launch() = TimelineZoom(20f, 10, prefs)
        launch().slide(1.25f)
        val restored = launch()
        assertEquals(1.25f, restored.factor)
        assertEquals(50f, restored.axis.slotPx)
        assertEquals(restored.axis.initialScroll, restored.scroll.value)
        assertEquals(1f, TimelineZoom(20f, 10).factor)
        restored.change(1f)
        assertEquals(1f, launch().factor)
    }

    @Test fun pagingKeepsPaletteWhileWaitingForNextDay() = checkPaging(Modifier)

    @Test fun pagingKeepsPaletteWithWrappedHeader() = checkPaging(Modifier.width(340.dp))

    private fun checkPaging(modifier: Modifier) {
        val loaded = CompletableDeferred<Unit>()
        val sunday = LocalDate.of(2026, 12, 27)
        val store = object : DayStore {
            override fun observe(date: LocalDate) = flow {
                if (date != sunday) loaded.await()
                emit(DaySnapshot(date, Project.entries, emptyList()))
            }
            override suspend fun save(before: DaySnapshot, next: List<Allocation>) = error("Unexpected edit")
        }
        val screen = WorkingTimeline(store, CoroutineScope(Dispatchers.Main.immediate)) {
            java.time.Clock.fixed(java.time.Instant.parse("2026-12-27T12:00:00Z"), java.time.ZoneOffset.UTC)
        }
        compose.runOnUiThread { screen.start() }
        compose.setContent { TimesheetAppTheme { WorkingDay(modifier, screen) } }
        compose.onNodeWithText("Sun 27").assertIsDisplayed()
        fun tile() = compose.onNodeWithText("ALPHA").fetchSemanticsNode().boundsInRoot
        val bounds = tile()
        compose.onNodeWithContentDescription("Next day").performClick()
        compose.onNodeWithText("Mon 28").assertIsDisplayed()
        compose.onNodeWithContentDescription("Monday 28 December 2026").assertIsDisplayed()
        assertEquals(bounds, tile())
        compose.runOnIdle {
            assertNull(screen.day)
            loaded.complete(Unit)
        }
        assertEquals(bounds, tile())
        compose.runOnIdle { screen.stop() }
    }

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
        compose.onNodeWithText("0 pending").assertIsDisplayed()
        compose.runOnIdle { counts.value = 1 }
        compose.onNodeWithContentDescription("Next day").performClick()
        compose.onNodeWithText("1 pending").assertIsDisplayed()
        compose.onNodeWithText("Saved locally").assertIsDisplayed()
        compose.runOnIdle { screen.stop() }
        counts.value = 2
        compose.runOnIdle { screen.start() }
        compose.onNodeWithText("2 pending").assertIsDisplayed()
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
        assertTrue(pager.bottom <= slider.top + 1f)
        repeat(2) { button("Zoom in").performClick() }
        val top = seven()
        compose.onRoot().performTouchInput { click(Offset(center.x, top + 20)) }
        text("ALPHA").performClick()
        text("Saving…").assertIsDisplayed()
        button("Local, switch to Server").assertIsNotEnabled()
        button("Previous day").assertIsNotEnabled()
        compose.runOnIdle { blocked.complete(Unit) }
        text("Couldn’t save edit").assertIsDisplayed()
        button("Local, switch to Server").assertIsNotEnabled()
        button("Next day").assertIsNotEnabled()
        text("Retry").performClick()
        button("Local, switch to Server").assertIsEnabled()
        button("ALPHA, 07:00–07:15").assertIsDisplayed()
        compose.onNodeWithContentDescription("Undo").assertIsEnabled()
        button("Next day").performClick()
        button("ALPHA, 07:00–07:15").assertDoesNotExist()
        compose.onNodeWithContentDescription("Undo").assertIsNotEnabled()
        text("150%").assertIsDisplayed()
        assertEquals(top, seven(), 1f)
        button("Today").performClick()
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
        compose.onNodeWithText("Saved locally").assertIsDisplayed()
        end.assertIsDisplayed()
        assertEquals(before, end.fetchSemanticsNode().boundsInRoot.center.y, 1f)
    }
}
