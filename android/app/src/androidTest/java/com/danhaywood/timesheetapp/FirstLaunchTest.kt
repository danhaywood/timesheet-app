package com.danhaywood.timesheetapp

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.test.core.app.ActivityScenario
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestRule

class FirstLaunchTest {
    private val fixture = SetupFixture()
    @get:Rule val storage: TestRule = fixture
    @get:Rule val compose = createEmptyComposeRule()

    private fun waitFor(label: String) {
        compose.waitUntil(10000) { compose.onAllNodesWithText(label).fetchSemanticsNodes().isNotEmpty() }
    }

    private fun tap(label: String) = compose.onNodeWithText(label).performScrollTo().performClick()

    private fun checkAddress() {
        waitFor("Set up this phone")
        compose.waitUntil(5000) { fixture.model.setup?.updating == false }
        compose.onNode(hasSetTextAction()).performTextReplacement(setupOrigin)
        tap("Check connection")
    }

    @Test fun legacyStoreKeepsOfflineAccessWithoutClaimingABaseline() {
        fixture.database { it.installation().update(Installation(state = SetupState.Legacy)) }
        ActivityScenario.launch(MainActivity::class.java).use {
            waitFor("Saved locally")
            compose.onNodeWithContentDescription("More options").performClick()
            compose.onNodeWithText("Connection").performClick()
            compose.onNodeWithText("No shared catalogue baseline", substring = true).assertIsDisplayed()
            assertEquals(0, fixture.calls.get())
        }
    }

    @Test fun missingMarkerCannotOpenOrOverwriteTheStore() {
        fixture.database { it.openHelper.writableDatabase.execSQL("DELETE FROM installation") }
        ActivityScenario.launch(MainActivity::class.java).use {
            waitFor("Retry")
            tap("Retry")
            waitFor("Retry")
            compose.onNodeWithText("Check connection").assertDoesNotExist()
            compose.onNodeWithContentDescription("More options").assertDoesNotExist()
            assertEquals(0, fixture.calls.get())
        }
    }

    @Test fun restartBeforeConfirmationRequiresAnotherCheck() {
        ActivityScenario.launch(MainActivity::class.java).use {
            checkAddress()
            waitFor("Review catalogue")
        }
        ActivityScenario.launch(MainActivity::class.java).use {
            waitFor("Set up this phone")
            compose.waitUntil(5000) { fixture.model.setup?.bound == true }
            compose.onNodeWithText(setupOrigin).assertExists()
            compose.onNode(hasSetTextAction()).assertDoesNotExist()
            compose.onNodeWithText("Get started").assertDoesNotExist()
            assertEquals(2, fixture.calls.get())
            tap("Check connection")
            waitFor("Review catalogue")
            assertEquals(4, fixture.calls.get())
        }
    }

    @Test fun changedBindingInvalidatesConfirmation() {
        ActivityScenario.launch(MainActivity::class.java).use {
            checkAddress()
            waitFor("Review catalogue")
            runBlocking { fixture.settings.write(null) }
            tap("Get started")
            waitFor("Connection changed. Choose Change server and check again.")
            assertNull(fixture.model.screen)
            compose.onNodeWithText("Get started").assertDoesNotExist()
        }
        fixture.database { assertFalse(it.installation().populated()) }
    }

    @Test fun confirmAndCheckOfflineRelaunch() {
        val interactive = androidx.test.platform.app.InstrumentationRegistry.getArguments()
            .getString("walkthrough") == "true"
        ActivityScenario.launch(MainActivity::class.java).use {
            waitFor("Set up this phone")
            compose.waitUntil(5000) { fixture.model.setup?.updating == false }
            compose.onNode(hasSetTextAction()).performTextReplacement(setupOrigin)
            if (interactive) {
                compose.waitUntil(240000) { fixture.model.screen?.day?.entries?.isNotEmpty() == true }
            } else {
                tap("Check connection")
                waitFor("Review catalogue")
                tap("Get started")
                waitFor("Saved locally")
                compose.runOnIdle {
                    val day = fixture.model.screen!!.day!!
                    assertNull(day.save(Allocation(day.activeProjects.first(), 540, 555)))
                }
                compose.waitUntil(5000) { fixture.model.screen!!.day!!.canUndo }
            }
        }
        fixture.reply = MobileReply(503)
        ActivityScenario.launch(MainActivity::class.java).use {
            waitFor("Saved locally")
            assertEquals(2, fixture.calls.get())
            assertTrue(fixture.model.screen!!.day!!.entries.isNotEmpty())
            if (interactive) repeat(100) { compose.waitForIdle(); Thread.sleep(100) }
        }
    }

    @Test fun reviewAndRestartOffline() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            waitFor("Set up this phone")
            tap("Try sample data")
            compose.onNodeWithText("Sample day").assertIsDisplayed()
            compose.onNodeWithText("Back to setup").performClick()
            assertEquals(0, fixture.calls.get())
            checkAddress()
            waitFor("Review catalogue")
            scenario.recreate()
            compose.onNodeWithText("Dan").assertExists()
            compose.onNodeWithText("Start and end times · 15 minutes").assertExists()
            compose.onNodeWithText("5").assertExists()
            compose.onAllNodesWithText("4").assertCountEquals(2)
            fixture.reply = MobileReply(403)
            tap("Get started")
            waitFor("Saved locally")
            val model = fixture.model
            assertEquals(2, fixture.calls.get())
            assertEquals(java.time.LocalDate.now(), model.screen!!.date)
            compose.runOnIdle {
                val day = model.screen!!.day!!
                assertTrue(day.entries.isEmpty())
                assertNull(day.save(Allocation(day.activeProjects.first(), 540, 600, "Offline")))
            }
            compose.waitUntil(5000) { model.screen!!.day!!.canUndo }
            compose.runOnIdle { model.screen!!.connection!!.disconnect() }
            compose.waitUntil(5000) { !model.screen!!.connection!!.updating }
        }
        ActivityScenario.launch(MainActivity::class.java).use {
            waitFor("Saved locally")
            assertEquals(2, fixture.calls.get())
            val screen = fixture.model.screen!!
            assertEquals("Offline", screen.day!!.entries.single().description)
            assertNull(runBlocking { fixture.settings.read() })
            compose.runOnIdle {
                screen.connection!!.edit(setupOrigin)
                screen.connection!!.check()
            }
            compose.waitUntil(5000) { !screen.connection!!.checking }
            assertEquals(CheckFailure.Denied.message, screen.connection!!.message)
            assertTrue(screen.editable)
            assertEquals("Offline", screen.day!!.entries.single().description)
            fixture.reply = MobileReply(200, mobileFixture()
                .replace("00000000-0000-0000-0000-000000000001", "00000000-0000-0000-0000-000000000002").toByteArray())
            compose.runOnIdle { screen.connection!!.check() }
            compose.waitUntil(5000) { !screen.connection!!.checking }
            assertEquals(CheckFailure.Invalid.message, screen.connection!!.message)
            assertTrue(screen.editable)
        }
    }

    @Test fun retryAndChangeServer() {
        ActivityScenario.launch(MainActivity::class.java).use {
            fixture.reply = MobileReply(401)
            checkAddress()
            waitFor(CheckFailure.Identity.message)
            compose.onNodeWithText("Get started").assertDoesNotExist()
            fixture.reply = MobileReply(200, mobileFixture().toByteArray())
            tap("Check connection")
            waitFor("Review catalogue")
            tap("Change server")
            waitFor("Set up this phone")
            compose.waitUntil(5000) { !fixture.model.setup!!.updating }
            compose.onNodeWithText("Check connection").assertIsNotEnabled()
            assertNull(runBlocking { fixture.settings.read() })
        }
    }
}
