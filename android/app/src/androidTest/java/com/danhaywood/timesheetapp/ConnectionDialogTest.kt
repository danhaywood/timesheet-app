package com.danhaywood.timesheetapp

import androidx.compose.ui.Modifier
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

    private fun start(reply: suspend (Int) -> MobileReply) {
        compose.runOnUiThread {
            connection = BackendConnection(scope, ConnectionFile(file), db.identities()::ownerIds,
                MobileTransport { reply(calls.incrementAndGet()) }) { LocalDate.parse("2026-12-14") }
            screen = WorkingTimeline(store, scope, connection)
            screen.start()
        }
        restore.setContent { TimesheetAppTheme { WorkingDay(Modifier, screen) } }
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
}
