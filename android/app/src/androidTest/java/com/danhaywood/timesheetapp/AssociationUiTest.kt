package com.danhaywood.timesheetapp

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.test.core.app.ActivityScenario
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestRule

class AssociationUiTest {
    private val fixture = SetupFixture()
    @get:Rule val storage: TestRule = fixture
    @get:Rule val compose = createEmptyComposeRule()

    private fun waitFor(label: String) {
        compose.waitUntil(10000) { compose.onAllNodesWithText(label).fetchSemanticsNodes().isNotEmpty() }
    }

    private fun refresh() {
        waitFor("Saved locally")
        compose.waitUntil(5000) { fixture.model.screen?.connection?.updating == false }
        compose.onNodeWithContentDescription("More options").performClick()
        compose.onNodeWithText("Sync").performClick()
    }

    private fun existing() = fixture.database { db ->
        val snapshot = setupCatalogue(mobileFixture().replace("\"projectCode\":\"OLD\"", "\"projectCode\":\"BA-M-ESTUIX\""))
        db.install(snapshot)
        fixture.settings.write(Binding(setupOrigin, snapshot.owner.id))
    }

    @Test fun reviewMissingThenRepeatOffline() {
        existing()
        fixture.catalogueReply = MobileReply(200, catalogueFixture { it.put("writable", true) })
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            refresh()
            waitFor("Confirm catalogue")
            compose.onNodeWithText("Confirm association").assertIsNotEnabled()
            compose.onNodeWithText("Cancel").performClick()
            fixture.database { assertNull(it.association().read()) }
            refresh()
            waitFor("Confirm catalogue")
            scenario.recreate()
            waitFor("Confirm catalogue")
            compose.onNodeWithText("project BA-M-ESTUIX · Missing from download").performScrollTo().assertIsDisplayed()
            compose.onNodeWithText("Keep unresolved items locally for later review").performScrollTo().performClick()
            compose.onNodeWithText("Confirm association").assertIsEnabled().performClick()
            waitFor("Catalogue associated")
            assertEquals(2, fixture.calls.get())
        }
        fixture.catalogueReply = MobileReply(503)
        ActivityScenario.launch(MainActivity::class.java).use {
            waitFor("Saved locally")
            assertEquals(2, fixture.calls.get())
            fixture.catalogueReply = MobileReply(200, catalogueFixture())
            refresh()
            waitFor("Catalogue sync")
            compose.onNodeWithText("Details").performClick()
            compose.onNodeWithText("project BA-M-ESTUIX · Missing from download").assertExists()
            fixture.database { db ->
                assertNull(db.association().evidence().single { it.record == "project/BA-M-ESTUIX" }.generation)
                assertTrue(db.projects().projects().any { it.code == "BA-M-ESTUIX" })
                assertTrue(db.pending().all().isEmpty())
            }
        }
    }

    @Test fun discardStaleAndInterruptedReview() {
        existing()
        ActivityScenario.launch(MainActivity::class.java).use {
            refresh()
            waitFor("Confirm catalogue")
        }
        ActivityScenario.launch(MainActivity::class.java).use {
            waitFor("Saved locally")
            compose.onNodeWithText("Confirm association").assertDoesNotExist()
            refresh()
            waitFor("Confirm catalogue")
            compose.onNodeWithText("Keep unresolved items locally for later review").performScrollTo().performClick()
            runBlocking { fixture.settings.write(null) }
            compose.onNodeWithText("Confirm association").performClick()
            waitFor("Retry")
            fixture.database { assertNull(it.association().read()) }
        }
    }

    @Test fun freshSetupUsesOnlyReviewedCatalogue() {
        fixture.catalogueReply = MobileReply(404)
        ActivityScenario.launch(MainActivity::class.java).use {
            waitFor("Set up this phone")
            compose.onNode(hasSetTextAction()).performTextReplacement(setupOrigin)
            fun checkServer() = compose.onNodeWithText("Check connection").performScrollTo().performClick()
            checkServer()
            waitFor(CheckFailure.Network.message)
            compose.onNodeWithText("Get started").assertDoesNotExist()
            fixture.catalogueReply = MobileReply(200, catalogueFixture(revisedCatalogue()))
            checkServer()
            waitFor("Review catalogue")
            compose.onNodeWithText("6").assertExists()
            fixture.catalogueReply = MobileReply(503)
            compose.onNodeWithText("Get started").performScrollTo().performClick()
            waitFor("Saved locally")
            assertEquals(4, fixture.calls.get())
            fixture.database { db ->
                assertEquals(6, db.projects().projects().size)
                assertEquals(16, db.association().evidence().size)
                assertEquals(setupOrigin, db.association().read()!!.origin)
            }
        }
    }
}
