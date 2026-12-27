package com.danhaywood.timesheetapp

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.test.core.app.ActivityScenario
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestRule

class CatalogueRefreshTest {
    private val fixture = SetupFixture(established = true)
    @get:Rule val storage: TestRule = fixture
    @get:Rule val compose = createEmptyComposeRule()
    private val screen get() = fixture.model.screen!!
    private val connection get() = screen.connection!!
    private val binding = Binding(setupOrigin, "00000000-0000-0000-0000-000000000001")

    private fun launch(bound: Boolean = true, exercise: (ActivityScenario<MainActivity>) -> Unit) {
        if (bound) runBlocking { fixture.settings.write(binding) }
        ActivityScenario.launch(MainActivity::class.java).use {
            waitFor("Saved locally")
            compose.waitUntil(5000) { !connection.updating }
            exercise(it)
        }
    }

    private fun waitFor(label: String) {
        compose.waitUntil(10000) { compose.onAllNodesWithText(label).fetchSemanticsNodes().isNotEmpty() }
    }

    private fun refresh() {
        compose.onNodeWithContentDescription("More options").performClick()
        compose.onNodeWithText("Sync").assertIsEnabled().performClick()
    }

    @Test fun offlineFavouriteSurvivesRecreationAndFreshViewModel() {
        launch(false) { scenario ->
            compose.waitUntil(5000) { !screen.favourites.busy }
            assertTrue(screen.favourites.ids.isEmpty())
            compose.runOnIdle { screen.favourites.toggle(screen.day!!.projects.single { it.code == "TDA1" }) }
            compose.waitUntil(5000) { !screen.favourites.busy }
            scenario.recreate()
            waitFor("Saved locally")
            assertEquals("TDA1",screen.day!!.activeProjects.first().code)
        }
        launch(false) {
            compose.waitUntil(5000) { !screen.favourites.busy }
            val day = screen.day!!
            assertTrue(day.isFavourite(day.activeProjects.first()))
            assertEquals("TDA1",day.activeProjects.first().code)
            assertEquals(0,fixture.calls.get())
            compose.waitUntil(5000) { screen.pendingCount == 0 }
        }
    }

    @Test fun refreshAcrossRotationThenRestart() {
        val gate = CompletableDeferred<Unit>()
        fixture.beforeReply = { gate.await() }
        fixture.reply = MobileReply(200, revisedCatalogue().toByteArray())
        launch { scenario ->
            refresh()
            waitFor("Downloading catalogue…")
            compose.onNodeWithText("Cancel").assertIsDisplayed()
            compose.runOnIdle { screen.refreshCatalogue() }
            scenario.recreate()
            waitFor("Downloading catalogue…")
            gate.complete(Unit)
            waitFor("0 uploaded · 4 downloaded")
            compose.onNodeWithText("Done").performClick()
            assertEquals(3, fixture.calls.get())
            compose.waitUntil(5000) { screen.day!!.activeProjects.any { it.code == "NEW" } }
            compose.onNodeWithText("0 pending").assertExists()
        }
        launch {
            assertTrue(screen.day!!.activeProjects.any { it.code == "NEW" })
            assertEquals(3, fixture.calls.get())
            refresh()
            waitFor("Catalogue already up to date")
        }
    }

    @Test fun combinedSummaryKeepsWarningsSeparate() {
        fixture.database {
            val c = downloadFixture()
            val rows = listOf(c.booking(1,600,origin = "ANDROID"),c.booking(2,630,"BA-CM"))
            fixture.activityReply = c.page(timesheet.shared.ActivityDay(setupMonday.toString(),1,rows,emptyList())).reply()
        }
        launch {
            refresh()
            waitFor("Activities · Read only")
            compose.onNodeWithText("0 uploaded · 2 downloaded").performScrollTo().assertIsDisplayed()
            compose.onNodeWithText("Reporting warnings (2)").performScrollTo().performClick()
            compose.onNodeWithText("$setupMonday · Overlapping bookings").performScrollTo().assertIsDisplayed()
            compose.onNodeWithText("Done").performClick()
            waitFor("Synced")
            compose.onNodeWithText("Synced").performClick()
            compose.onNodeWithText("0 pending · 0 blocked").performScrollTo().assertIsDisplayed()
            compose.onNodeWithText("Reporting warnings (2)").performScrollTo().performClick()
            compose.onNodeWithText("$setupMonday · Overlapping bookings").performScrollTo().assertIsDisplayed()
            compose.onNodeWithText("Sync now").assertIsEnabled()
        }
    }

    @Test fun backgroundWakeDefersDuringDraftAndAfterRotation() {
        fixture.database { db ->
            val store = RoomDayStore(db)
            val day = store.observe(setupMonday).first()
            store.save(day,listOf(Allocation(day.projects.single { it.code == "TDA1" },540,600)))
        }
        launch { scenario ->
            compose.runOnIdle { screen.select(setupMonday) }
            compose.waitUntil(5000) { screen.day?.entries?.size == 1 }
            val coordinator = connection.coordinator!!
            val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
            val scheduled = CompletableDeferred<Long>()
            val runtime = SyncRuntime(coordinator,object : Wakeups {
                override fun periodic() = Unit
                override fun connected() = true
                override fun schedule(at: Long, delay: Long) { if (delay == 0L) scheduled.complete(at) }
            },scope)
            try {
                compose.runOnIdle {
                    runtime.attach(screen)
                    val day = screen.day!!
                    day.editor = AllocationDraft(day.entries.single(),day.entries)
                    runtime.visibility(false)
                }
                compose.waitUntil(5000) { scheduled.isCompleted }
                scenario.recreate()
                assertFalse(runBlocking { runtime.wake(false,setupMonday) })
                assertEquals(0,fixture.calls.get())
                compose.runOnIdle { screen.day!!.editor = null }
                val gate = CompletableDeferred<Unit>()
                fixture.beforeReply = { gate.await() }
                val delivery = scope.async { runtime.wake(false,setupMonday) }
                compose.waitUntil(5000) { fixture.calls.get() == 1 }
                compose.runOnIdle {
                    val day = screen.day!!
                    day.editor = AllocationDraft(day.entries.single(),day.entries)
                }
                gate.complete(Unit)
                compose.waitUntil(5000) { delivery.isCompleted }
                assertFalse(runBlocking { delivery.await() })
                assertNotNull(screen.day!!.editor)
                assertEquals(1,screen.pendingCount)
                assertNull(runBlocking { coordinator.db.syncState().completeAt })
            } finally {
                compose.runOnIdle { runtime.detach(screen) }
                scope.cancel()
            }
        }
    }

    @Test fun reviewBookingAcrossDatesAndRejectStaleSelection() {
        val target = setupMonday.plusDays(3)
        fixture.database { db ->
            val store = RoomDayStore(db)
            val day = store.observe(target).first()
            val project = day.projects.single { it.code == "TDA1" }
            store.save(day,listOf(Allocation(project,540,600,"Outstanding")))
        }
        launch {
            waitFor("1 pending")
            val db = connection.coordinator!!.db
            val saved = runBlocking { db.dashboard().saves.single() }
            val key = saved.parts.keys.single()
            compose.onNodeWithText("1 pending").performClick()
            compose.onNodeWithText("Waiting (1)").performScrollTo().performClick()
            compose.onNodeWithText("Outstanding",substring = true).performScrollTo().assertIsDisplayed()
            compose.onNodeWithText("Review booking").performScrollTo().performClick()
            compose.waitUntil(5000) { screen.day?.editor != null }
            compose.runOnIdle {
                assertEquals(target,screen.date)
                screen.day!!.editor = null
            }
            runBlocking {
                val store = RoomDayStore(db)
                val day = store.observe(target).first()
                store.save(day,emptyList())
            }
            compose.waitUntil(5000) { screen.day?.entries?.isEmpty() == true }
            compose.runOnIdle { screen.reviewOutstanding(saved,key) }
            compose.waitUntil(5000) { screen.reviewMessage != null }
            assertNull(screen.day?.editor)
        }
    }

    @Test fun partialRefreshAndServerIsolation() {
        fixture.database { db ->
            val store = RoomDayStore(db)
            val project = store.observe(setupMonday).first().projects.single { it.code == "TDA1" }
            store.saveProject(project, project.copy(description = "Local"))
        }
        launch {
            compose.runOnIdle { screen.select(setupMonday) }
            compose.waitUntil(5000) { screen.editable }
            compose.onNodeWithContentDescription("Local, switch to Server").performClick()
            compose.waitUntil(5000) { connection.preview.cached != null }
            val week = connection.preview.cached
            compose.onNodeWithContentDescription("Server, switch to Local").performClick()
            fixture.reply = MobileReply(200, revisedCatalogue().toByteArray())
            refresh()
            waitFor("1 web corrections · See Local status for history")
            compose.onNodeWithText("Details").performClick()
            compose.onNodeWithText("project TDA1 · Web correction").performScrollTo().assertIsDisplayed()
            compose.onNodeWithText("Done").performClick()
            compose.onNodeWithText("0 pending").assertExists()
            compose.onNodeWithText("Saved locally").performClick()
            waitFor("Correction history (1)")
            compose.onNodeWithText("Correction history (1)").performScrollTo().performClick()
            compose.onNodeWithText("Phone · Local").performScrollTo().assertIsDisplayed()
            compose.onNodeWithText("Web · Web").performScrollTo().assertIsDisplayed()
            assertSame(week, connection.preview.cached)
            assertEquals(setupMonday, screen.date)
        }
    }

    @Test fun keepBookingHistoryWhenItsProjectIsRetired() {
        launch {
            compose.runOnIdle {
                val day = screen.day!!
                val project = day.projects.single { it.code == "TDA1" }
                assertNull(day.save(Allocation(project, 540, 600)))
            }
            compose.waitUntil(5000) { screen.day!!.canUndo && screen.editable }
            fixture.reply = MobileReply(200, revisedCatalogue().toByteArray())
            refresh()
            waitFor("Catalogue sync")
            compose.onNodeWithText("Done").performClick()
            compose.waitUntil(5000) { !screen.day!!.entries.single().project.active }
            compose.onNodeWithContentDescription("Undo").performClick()
            compose.waitUntil(5000) { screen.day!!.canRedo && screen.editable }
            assertTrue(screen.day!!.entries.isEmpty())
            compose.onNodeWithContentDescription("Redo").performClick()
            compose.waitUntil(5000) { screen.day!!.entries.isNotEmpty() && screen.editable }
            assertFalse(screen.day!!.entries.single().project.active)
        }
    }

    @Test fun failedRefreshKeepsLocalWork() {
        launch {
            fixture.reply = MobileReply(403)
            refresh()
            for ((error, next) in listOf(CheckFailure.CatalogueDenied to MobileReply(503),
                CheckFailure.Network to MobileReply(200, "{}".toByteArray()),
                CheckFailure.Invalid to MobileReply(200, mobileFixture().toByteArray()))) {
                waitFor(error.message)
                fixture.reply = next
                compose.onNodeWithText("Retry").performClick()
            }
            waitFor("Catalogue already up to date")
            assertTrue(screen.editable)
        }
    }

    @Test fun missingConnectionAndLegacyDoNotDownload() {
        launch(false) {
            refresh()
            waitFor("Check your connection before refreshing the catalogue.")
            compose.onNodeWithText("Connection").performClick()
            compose.onNodeWithText("Check connection").assertIsNotEnabled()
        }
        fixture.database { it.installation().update(Installation(state = SetupState.Legacy)) }
        launch {
            refresh()
            waitFor("This installation has no shared catalogue baseline. You can keep working offline.")
            assertEquals(0, fixture.calls.get())
        }
    }

    @Test fun lateDownloadCannotSurviveRebindingOrDisruptAnEditor() {
        val gate = CompletableDeferred<Unit>()
        val finished = CompletableDeferred<Unit>()
        fixture.beforeReply = { withContext(NonCancellable) { gate.await(); finished.complete(Unit) } }
        fixture.reply = MobileReply(200, revisedCatalogue().toByteArray())
        launch {
            refresh()
            compose.waitUntil(5000) { fixture.calls.get() == 1 }
            compose.runOnIdle { connection.disconnect() }
            compose.waitUntil(5000) { !connection.updating }
            fixture.beforeReply = {}
            compose.runOnIdle { connection.edit(setupOrigin); connection.check() }
            compose.waitUntil(5000) { connection.bound }
            gate.complete(Unit)
            compose.waitUntil(5000) { finished.isCompleted }
            compose.runOnIdle {
                val day = screen.day!!
                val draft = AllocationDraft(Allocation(day.activeProjects.first(), 540, 555), day.entries)
                day.editor = draft
                screen.refreshCatalogue()
                assertSame(draft, day.editor)
            }
            assertEquals(2, fixture.calls.get())
            fixture.database { assertEquals(5, it.projects().projects().size) }
        }
    }
}
