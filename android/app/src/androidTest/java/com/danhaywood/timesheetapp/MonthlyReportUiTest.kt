package com.danhaywood.timesheetapp

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.Density
import androidx.test.platform.app.InstrumentationRegistry
import com.danhaywood.timesheetapp.ui.theme.TimesheetAppTheme
import java.time.*
import java.util.UUID
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class MonthlyReportUiTest {
    @get:Rule val compose = createComposeRule()
    private val clock = Clock.fixed(Instant.parse("2026-12-20T12:00:00Z"), ZoneOffset.UTC)
    private val scope = CoroutineScope(Dispatchers.Main.immediate)
    private fun text(value: String) = compose.onNodeWithText(value)
    private fun await(value: String) {
        compose.waitUntil(5000) { compose.onAllNodesWithText(value).fetchSemanticsNodes().isNotEmpty() }
    }

    @Test fun offlineTwoMonthBreakdown() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val name = "demo-${UUID.randomUUID()}.db"
        var db = TimesheetDatabase.open(context, name)
        try {
            val store = RoomDayStore(db)
            db.seedLegacy()
            val acme = store.addClient("Acme")
            val north = store.addClient("Northwind")
            val nov = store.observe(LocalDate.of(2026, 11, 12)).first()
            store.save(nov, listOf(
                Allocation(Project.Alpha, 360, 540), Allocation(Project.Beta, 555, 645),
                Allocation(Project.Gamma, 660, 780), Allocation(Project.Domestic, 780, 825)
            ))
            val dec = store.observe(LocalDate.now(clock)).first()
            store.save(dec, listOf(Allocation(Project.Alpha, 420, 450)))
            store.saveProject(Project.Alpha, Project.Alpha.copy(client = acme))
            store.saveProject(Project.Beta, Project.Beta.copy(client = acme))
            store.saveProject(Project.Gamma, Project.Gamma.copy(client = north))
            db.close()
            db = TimesheetDatabase.open(context, name)
            val screen = WorkingTimeline(RoomDayStore(db), scope) { clock }
            compose.runOnUiThread { screen.start() }
            compose.setContent { TimesheetAppTheme { WorkingDay(Modifier, screen) } }
            compose.waitUntil(5000) { screen.editable }
            repeat(2) { compose.onNodeWithContentDescription("Zoom in").performClick() }
            compose.runOnIdle { screen.day!!.save(screen.day!!.entries.single().copy(description = "Review")) }
            compose.waitUntil(5000) { screen.day?.canUndo == true }
            compose.onNodeWithContentDescription("Undo").performClick()
            compose.waitUntil(5000) { screen.day?.canRedo == true }
            val y = text("07:00").fetchSemanticsNode().boundsInRoot.center.y
            compose.onNodeWithContentDescription("More options").performClick()
            text("Totals").performClick()
            text("November 2026").assertIsDisplayed()
            await("6h 30m")
            text("Acme").assertIsDisplayed()
            text("4h 30m").assertIsDisplayed()
            text("Northwind").performScrollTo().assertIsDisplayed()
            text("By project").performScrollTo().performClick()
            text("7h 15m").assertIsDisplayed()
            compose.onNode(hasText("DOMESTIC") and hasAnyAncestor(isDialog())).performScrollTo().assertIsDisplayed()
            text("Current month").performScrollTo().performClick()
            text("December 2026").assertIsDisplayed()
            await("Recorded time")
            compose.onAllNodesWithText("30m").assertCountEquals(2)
            text("Previous month").performClick()
            await("7h 15m")
            text("Close").performClick()
            text("150%").assertIsDisplayed()
            assertEquals(y, text("07:00").fetchSemanticsNode().boundsInRoot.center.y, 1f)
            compose.onNodeWithContentDescription("Redo").assertIsEnabled().performClick()
            compose.waitUntil(5000) { screen.day?.canUndo == true }
            compose.onNodeWithContentDescription("Undo").assertIsEnabled()
            assertEquals(LocalDate.now(clock), screen.date)
        } finally {
            scope.cancel()
            db.close()
            context.deleteDatabase(name)
        }
    }

    @Test fun retryAndLargeText() {
        val gate = CompletableDeferred<Unit>()
        var calls = 0
        val rows = (1..20).map {
            ProjectMinutes("$it", "A long project title number $it", null, false, Project.Alpha.argb, 75, null, null)
        }
        val store = object : MonthlyStore {
            override fun totals(month: YearMonth) = flow {
                if (month.monthValue == 11) {
                    gate.await()
                    emit(emptyList())
                } else {
                    check(++calls > 1)
                    emit(rows)
                }
            }
        }
        val report = MonthlyReport(store) { YearMonth.now(clock) }
        compose.setContent {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, 1.5f)) {
                TimesheetAppTheme { TotalsDialog(report) {} }
            }
        }
        text("Current month").performClick()
        gate.complete(Unit)
        text("Retry").performScrollTo().performClick()
        compose.onNodeWithText("Projects without a client", substring = true).performScrollTo().assertIsDisplayed()
        text("By project").performScrollTo().performClick()
        text("25h").performScrollTo().assertIsDisplayed()
        compose.onNode(hasScrollToIndexAction()).performScrollToNode(hasText(rows.last().name))
        text(rows.last().name).assertIsDisplayed()
        compose.onNode(hasScrollToIndexAction()).performScrollToIndex(0)
        text("Previous month").performClick()
        text("No time recorded this month.").performScrollTo().assertIsDisplayed()
        text("25h").assertDoesNotExist()
    }
}
