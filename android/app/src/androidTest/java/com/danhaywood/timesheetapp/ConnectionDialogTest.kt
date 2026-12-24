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

    private fun start(fontScale: Float = 1f, wide: Boolean = false, reply: suspend (Int) -> MobileReply) {
        compose.runOnUiThread {
            connection = BackendConnection(scope, ConnectionFile(file), db.identities()::ownerIds,
                MobileTransport { reply(calls.incrementAndGet()) }) { LocalDate.parse("2026-12-14") }
            screen = WorkingTimeline(store, scope, connection)
            screen.start()
        }
        restore.setContent {
            CompositionLocalProvider(LocalDensity provides Density(if (wide) 1.5f else LocalDensity.current.density, fontScale)) {
                TimesheetAppTheme { WorkingDay(Modifier, screen) }
            }
        }
        compose.waitUntil(5000) { screen.editable && !connection.updating }
    }

    private fun tap(text: String) = compose.onNodeWithText(text).performScrollTo().performClick()
    private fun open() {
        compose.onNodeWithContentDescription("More options").performClick()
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
        compose.onNodeWithContentDescription("Local, switch to Server").performClick()
        compose.waitUntil(5000) { connection.preview.cached != null }
        compose.onNodeWithContentDescription("Server, switch to Local").assertIsDisplayed()
        compose.onNodeWithText("Read-only").assertIsDisplayed()
    }

    private fun zoomOut() {
        compose.onNodeWithContentDescription("Timeline zoom")
            .performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.SetProgress) { it(0.25f) }
        compose.waitForIdle()
    }

    @Test fun correctOverlaps() {
        connect(font = 1.35f)
        val project = screen.day!!.activeProjects.first()
        val capture = AllocationRow(UUID.randomUUID().toString(), project.id.toString(), sunday.toString(),
            540, 570, "Capture")
        val web = capture.copy(id = UUID.randomUUID().toString(), end = 600, description = "Correction",
            origin = ActivityOrigin.WEB)
        runBlocking {
            db.timesheet().insert(capture)
            db.timesheet().insert(web)
        }
        compose.waitUntil(5000) { screen.day!!.entries.size == 2 }
        zoomOut()
        val warning = compose.onNodeWithContentDescription("Overlapping activities (2)")
        warning.assertIsDisplayed()
        val secondary = compose.onNodeWithContentDescription("Correction, Overlap, WEB", substring = true)
        val primary = compose.onNodeWithContentDescription("Capture, Overlap, ANDROID", substring = true)
        assertTrue(secondary.fetchSemanticsNode().boundsInRoot.width < primary.fetchSemanticsNode().boundsInRoot.width)
        secondary.performTouchInput { click(center) }
        compose.onNodeWithText("Choose a time").assertIsDisplayed()
        compose.onNodeWithText("Cancel").performClick()
        assertNull(screen.day!!.editor)
        repeat(2) { step ->
            warning.performClick()
            compose.onNodeWithText("WEB · Correction", substring = true).performScrollTo().performClick()
            compose.onNodeWithTag("description").assertTextContains("Correction")
            compose.onNodeWithContentDescription("Start 15 minutes later").performScrollTo().performClick()
            compose.onNodeWithText("Save").performClick()
            compose.waitUntil(5000) {
                screen.editable && screen.day!!.entries.single { it.id.toString() == web.id }.start == 555 + step * 15
            }
        }
        warning.assertDoesNotExist()
        assertNotNull(runBlocking { db.pending().head() })
        compose.onNodeWithContentDescription("Undo").performClick()
        compose.waitUntil(5000) { screen.editable && screen.day!!.canRedo }
        warning.assertIsDisplayed()
        compose.onNodeWithContentDescription("Redo").performClick()
        compose.waitUntil(5000) { screen.editable && !screen.day!!.canRedo }
        warning.assertDoesNotExist()
    }

    @Test fun inspectConcurrentLanes() {
        runBlocking { ConnectionFile(file).write(Binding(origin, "00000000-0000-0000-0000-000000000001")) }
        val response = runner.context.assets.open("mobile.response.json").bufferedReader().use { it.readText() }
            .replace("\"startSecond\":39600", "\"startSecond\":36000")
            .replace("\"startSecond\":85500", "\"startSecond\":36000")
        start { MobileReply(200, response.toByteArray()) }
        compose.runOnIdle { screen.select(sunday) }
        compose.waitUntil(5000) { screen.editable }
        zoomOut()
        val before = screen.viewport!!.scroll.value
        openWeek()
        val cards = listOf("Design", "Build", "Done").map {
            compose.onNodeWithContentDescription(", $it,", substring = true).fetchSemanticsNode().boundsInRoot
        }.sortedBy { it.left }
        assertTrue(cards.all { it.width > 0 && kotlin.math.abs(it.width - cards.first().width) <= 1f })
        assertTrue(cards.zipWithNext().all { (a,b) -> a.right <= b.left })
        compose.onNodeWithContentDescription("Overlapping activities (3)").performClick()
        compose.onNodeWithText("TDA2", substring = true).performScrollTo().performClick()
        compose.onNodeWithText("Build").assertIsDisplayed()
        compose.onNodeWithText("Save").assertDoesNotExist()
        compose.onNodeWithText("Close").performClick()
        compose.onNodeWithContentDescription("Server, switch to Local").performClick()
        assertEquals(before, screen.viewport!!.scroll.value)
        assertTrue(screen.day!!.entries.isEmpty())
        assertNull(runBlocking { db.pending().head() })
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
        compose.onNodeWithContentDescription("More options").performClick()
        compose.onNodeWithText("Projects").assertDoesNotExist()
        compose.onNodeWithText("Totals").assertDoesNotExist()
        compose.onNodeWithText("Off grid (1)").performClick()
        compose.onNodeWithText("04:00", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Close").performClick()
        compose.onNodeWithContentDescription("WI#001", substring = true)
            .performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
        compose.onNodeWithText("Tickets · WI#001").assertIsDisplayed()
        compose.onNodeWithText("Close").performClick()
        compose.onNodeWithContentDescription("Server, switch to Local").performClick()
        assertEquals(top, screen.viewport!!.scroll.value)
        openWeek()
        assertEquals(1, calls.get())
        compose.onNodeWithContentDescription("Refresh").performClick()
        compose.waitUntil(5000) { connection.preview.failure == CheckFailure.Denied }
        compose.onNodeWithText("Retry").performClick()
        compose.waitUntil(5000) { connection.preview.cached != null }
        compose.onNodeWithContentDescription("Server, switch to Local").performClick()
        assertEquals(before, snapshot())
        compose.onNodeWithContentDescription("Undo").performClick()
        compose.waitUntil(5000) { screen.editable && screen.day!!.canRedo }
        openWeek()
        compose.onNodeWithContentDescription("Server, switch to Local").performClick()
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
        compose.onNodeWithContentDescription("Server, switch to Local").performClick()
        compose.onNodeWithContentDescription("Local, switch to Server").assertIsDisplayed()
        assertEquals(sunday.minusDays(1), screen.date)
        compose.onNodeWithText("25%").assertIsDisplayed()
        assertEquals(1, calls.get())
    }

    @Test fun missingBindingOffersConnectionWithoutReading() {
        start { error("Unexpected request") }
        compose.onNodeWithContentDescription("Local, switch to Server").performClick()
        compose.onNodeWithText("Check connection").assertIsNotEnabled()
        compose.onNodeWithText("Back").performClick()
        compose.onNodeWithContentDescription("Local, switch to Server").assertIsDisplayed()
        assertEquals(0, calls.get())
    }

    @Test fun compactHeaderKeepsBothRowsAligned() {
        connect()
        fun bounds(label: String) = compose.onNodeWithContentDescription(label).fetchSemanticsNode().boundsInRoot
        val first = listOf("Previous day", "Sunday 20 December 2026", "Next day", "Today", "Undo", "Redo",
            "Local, switch to Server", "More options").map(::bounds)
        val minimum = 48 * compose.density.density - 1
        first.forEach {
            assertTrue("Expected at least $minimum px, got $it in $first", it.width >= minimum && it.height >= minimum)
            assertEquals(first.first().center.y, it.center.y, 1f)
        }
        first.zipWithNext().forEach { (a, b) -> assertTrue(a.right <= b.left + 1f) }
        val slider = bounds("Timeline zoom")
        assertTrue(slider.center.y > first.first().bottom)
        val reset = bounds("Reset zoom")
        assertTrue(slider.center.x < bounds("Zoom in").center.x)
        assertTrue(bounds("Zoom in").right <= reset.left + 1f)
        val top = compose.onNodeWithTag("timeGrid").fetchSemanticsNode().boundsInRoot.top
        compose.onNodeWithText("Saved locally").performClick()
        compose.onNodeWithText("Saved on this device only", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Close").performClick()
        openWeek()
        assertEquals(reset, bounds("Reset zoom"))
        assertEquals(first.last(), bounds("More options"))
        assertEquals(first[6], bounds("Server, switch to Local"))
        assertEquals((first[4].left + first[5].right) / 2f, bounds("Refresh").center.x, 1f)
        assertEquals(top, compose.onNodeWithTag("timeGrid").fetchSemanticsNode().boundsInRoot.top, 1f)
        compose.onNodeWithText("Read-only").performClick()
        compose.onNodeWithText("Dan · Fetched", substring = true).assertIsDisplayed()
    }

    @Test fun wideHeaderOffersBothSourcesAndAboutConnection() {
        start(wide = true) { error("Unexpected request") }
        compose.onNodeWithContentDescription("Local").assertIsSelected()
        compose.onNodeWithContentDescription("Server").assertIsNotSelected()
        compose.onNodeWithContentDescription("More options").performClick()
        compose.onNodeWithText("About").performClick()
        compose.onNodeWithText("Connection").performClick()
        compose.onNodeWithText("Check connection").assertIsNotEnabled()
    }
}
