package com.danhaywood.timesheetapp

import androidx.compose.ui.Modifier
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import com.danhaywood.timesheetapp.ui.theme.TimesheetAppTheme
import java.time.LocalDate
import java.time.YearMonth
import java.util.UUID
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import org.junit.*
import org.junit.Assert.*

class ConnectionDialogTest {
    @get:Rule val compose = createComposeRule()
    private val runner = InstrumentationRegistry.getInstrumentation()
    private val context = runner.targetContext
    private val name = "connection-${UUID.randomUUID()}"
    private val db = TimesheetDatabase.open(context, "$name.db")
    private val store = RoomDayStore(db)
    private val file = context.cacheDir.resolve(name)
    private val scope = CoroutineScope(Dispatchers.Main.immediate)
    private val success = MobileReply(200, runner.context.assets.open("mobile.response.json").use { it.readBytes() })
    private val origin = "https://mini.example.ts.net"
    private val calls = AtomicInteger()
    private val restore = StateRestorationTester(compose)
    private lateinit var connection: BackendConnection
    private lateinit var screen: WorkingTimeline

    @After fun cleanup() {
        scope.cancel()
        db.close()
        context.deleteDatabase("$name.db")
        file.delete()
    }

    private fun start(fontScale: Float = 1f, reply: suspend (Int) -> MobileReply) {
        compose.runOnUiThread {
            connection = BackendConnection(scope, ConnectionFile(file), db.identities()::ownerIds,
                MobileTransport { reply(calls.incrementAndGet()) }) { LocalDate.parse("2026-12-14") }
            screen = WorkingTimeline(store, scope, connection)
            screen.start()
        }
        restore.setContent {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale)) {
                TimesheetAppTheme { WorkingDay(Modifier, screen) }
            }
        }
        compose.waitUntil(5000) { screen.editable && !connection.updating }
    }

    private fun tap(text: String) = compose.onNodeWithText(text).performScrollTo().performClick()
    private fun open() {
        compose.onNodeWithContentDescription("About").performClick()
        compose.onNodeWithText("Connection").performClick()
        compose.onNode(hasSetTextAction()).performTextReplacement("http://mini.example.ts.net")
        compose.onNodeWithText("Check connection").assertIsNotEnabled()
        compose.onNode(hasSetTextAction()).performTextReplacement(origin)
        assertEquals(0, calls.get())
    }

    private fun checkResult(text: String) {
        tap("Check connection")
        compose.waitUntil(5000) { !connection.checking }
        compose.onNodeWithText(text).performScrollTo().assertIsDisplayed()
    }

    @Test fun denialRetryAndDisconnectPreserveLocalWork() {
        start { when (it) {
            1 -> MobileReply(401)
            2 -> MobileReply(403)
            else -> success
        } }
        compose.runOnIdle {
            val day = screen.day!!
            assertNull(day.save(Allocation(day.activeProjects.first(), 540, 600)))
        }
        compose.waitUntil(5000) { screen.editable && screen.day!!.canUndo }
        val date = screen.date
        fun snapshot() = runBlocking {
            listOf(store.observe(date).first(), store.totals(YearMonth.from(date)).first(),
                db.pending().head(), db.identities().ownerIds(), db.identities().base())
        }
        val before = snapshot()
        assertNotNull(before[2])
        open()
        checkResult(CheckFailure.Identity.message)
        checkResult(CheckFailure.Denied.message)
        checkResult("Last check succeeded · Dan")
        tap("Disconnect")
        compose.waitUntil(5000) { !connection.updating }
        compose.onNodeWithText("Disconnected").assertExists()
        compose.onNodeWithText("Back").performClick()
        compose.onNodeWithText("Close").performClick()
        assertEquals(before, snapshot())
        compose.onNodeWithContentDescription("Undo").performClick()
        compose.waitUntil(5000) { screen.editable && screen.day!!.entries.isEmpty() }
    }

    @Test fun recreationAndDisconnectIgnoreLateResponse() {
        val release = CompletableDeferred<Unit>()
        val done = CompletableDeferred<Unit>()
        start {
            withContext(NonCancellable) {
                release.await()
                done.complete(Unit)
                success
            }
        }
        try {
            open()
            tap("Check connection")
            compose.waitUntil(5000) { calls.get() == 1 }
            restore.emulateSavedInstanceStateRestore()
            compose.onNodeWithText("Check connection").assertIsNotEnabled()
            tap("Disconnect")
            release.complete(Unit)
            compose.waitUntil(5000) { done.isCompleted && !connection.updating }
            compose.onNodeWithText("Disconnected").assertExists()
            assertEquals(1, calls.get())
            assertFalse(file.exists())
        } finally {
            release.complete(Unit)
        }
    }
    private val sunday = LocalDate.parse("2026-12-20")
    private fun connect(font: Float = 1f) {
        runBlocking { ConnectionFile(file).write(Binding(origin, "00000000-0000-0000-0000-000000000001")) }
        start(font) { if (it == 2) MobileReply(403) else success }
        compose.runOnIdle { screen.select(sunday) }
        compose.waitUntil(5000) { screen.editable }
    }

    private fun openWeek() {
        compose.onNodeWithText("Server").performClick()
        compose.waitUntil(5000) { connection.preview.cached != null }
        compose.onNodeWithText("Server").assertIsSelected()
        compose.onNodeWithText("Read-only").assertIsDisplayed()
    }

    @Test fun compareWithoutChangingLocalWork() {
        connect()
        compose.runOnIdle {
            val day = screen.day!!
            assertNull(day.save(Allocation(day.activeProjects.first(), 540, 600)))
        }
        compose.waitUntil(5000) { screen.editable && screen.day!!.canUndo }
        fun snapshot() = runBlocking {
            listOf(store.observe(sunday).first(), store.totals(YearMonth.from(sunday)).first(),
                db.pending().head(), db.identities().ownerIds(), db.identities().base())
        }
        val before = snapshot()
        assertNotNull(before[2])
        repeat(2) { compose.onNodeWithContentDescription("Zoom in").performClick() }
        compose.onNodeWithTag("timeGrid").performTouchInput { swipeUp() }
        compose.waitForIdle()
        val top = screen.viewport!!.scroll.value
        openWeek()
        compose.onNodeWithText("150%").assertIsDisplayed()
        assertEquals(top, screen.viewport!!.scroll.value)
        compose.onNodeWithContentDescription("Undo").assertDoesNotExist()
        compose.onNodeWithText("Projects").assertDoesNotExist()
        compose.onNodeWithText("Totals").assertDoesNotExist()
        compose.onNodeWithTag("timeGrid").performTouchInput { longClick(center) }
        compose.onNodeWithText("Save").assertDoesNotExist()
        compose.onNodeWithText("Off grid (1)").performClick()
        compose.onNodeWithText("Unscheduled", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Close").performClick()
        compose.onNodeWithContentDescription("WI#001", substring = true)
            .performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
        compose.onNodeWithText("Tickets · WI#001").assertIsDisplayed()
        compose.onNodeWithText("Close").performClick()
        compose.onNodeWithText("Local").performClick()
        assertEquals(top, screen.viewport!!.scroll.value)
        openWeek()
        assertEquals(1, calls.get())
        compose.onNodeWithText("Refresh").performClick()
        compose.waitUntil(5000) { connection.preview.failure == CheckFailure.Denied }
        compose.onNodeWithText("Retry").performClick()
        compose.waitUntil(5000) { connection.preview.cached != null }
        compose.onNodeWithText("Local").performClick()
        assertEquals(before, snapshot())
        compose.onNodeWithContentDescription("Undo").performClick()
        compose.waitUntil(5000) { screen.editable && screen.day!!.canRedo }
        openWeek()
        compose.onNodeWithText("Local").performClick()
        compose.onNodeWithContentDescription("Redo").assertIsEnabled()
    }

    @Test fun sharedDayAndZoomSurviveRecreationWithLargeText() {
        connect(1.4f)
        openWeek()
        repeat(3) { compose.onNodeWithContentDescription("Zoom out").performClick() }
        compose.onNodeWithContentDescription("Previous day").performClick()
        compose.waitUntil(5000) { screen.editable }
        restore.emulateSavedInstanceStateRestore()
        compose.onNodeWithText("No activities", substring = true).assertIsDisplayed()
        compose.onNodeWithText("25%").assertIsDisplayed()
        compose.onNodeWithText("Local").performClick()
        compose.onNodeWithText("Local").assertIsSelected()
        assertEquals(sunday.minusDays(1), screen.date)
        compose.onNodeWithText("25%").assertIsDisplayed()
        assertEquals(1, calls.get())
    }

    @Test fun missingBindingOffersConnectionWithoutReading() {
        start { error("Unexpected request") }
        compose.onNodeWithText("Server").performClick()
        compose.onNodeWithText("Check connection").assertIsNotEnabled()
        compose.onNodeWithText("Back").performClick()
        compose.onNodeWithText("Local").assertIsSelected()
        assertEquals(0, calls.get())
    }
}
