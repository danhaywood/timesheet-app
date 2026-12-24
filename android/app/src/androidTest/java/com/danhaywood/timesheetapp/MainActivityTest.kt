package com.danhaywood.timesheetapp

import android.content.Intent
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.compose.ui.test.*
import androidx.test.espresso.Espresso
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import org.junit.Rule
import org.junit.Test

class MainActivityTest {
    @get:Rule val fixture: org.junit.rules.TestRule = SetupFixture(established = true)
    @get:Rule
    val compose = createEmptyComposeRule()

    @Test fun aboutIdentifiesInstalledBuildAndKeepsZoom() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val info = context.packageManager.getPackageInfo(context.packageName,
            android.content.pm.PackageManager.PackageInfoFlags.of(0))
        val intent = Intent(context, MainActivity::class.java).putExtra("sample", true)
        ActivityScenario.launch<MainActivity>(intent).use {
            compose.onNodeWithContentDescription("Zoom in").performClick()
            compose.onNodeWithContentDescription("About").performClick()
            compose.onNodeWithText("Connection").assertDoesNotExist()
            compose.onNodeWithText("Version ${info.versionName} (${info.longVersionCode})").assertIsDisplayed()
            compose.onNodeWithText("Build type · debug").assertIsDisplayed()
            compose.onNodeWithText("Installed · ", substring = true).assertIsDisplayed()
            val id = SemanticsMatcher("12-digit APK ID") { node ->
                node.config.getOrElse(androidx.compose.ui.semantics.SemanticsProperties.Text) { emptyList() }
                    .any { Regex("APK ID · [0-9a-f]{12}").matches(it.text) }
            }
            compose.waitUntil(5000) { compose.onAllNodes(id).fetchSemanticsNodes().isNotEmpty() }
            compose.onNodeWithText("Close").performClick()
            compose.onNodeWithText("125%").assertIsDisplayed()
            compose.onNodeWithContentDescription("About").performClick()
            compose.onNode(hasText("Close") and hasAnyAncestor(isDialog())).assertIsDisplayed()
            Espresso.pressBack()
            compose.onNodeWithText("Close").assertDoesNotExist()
        }
    }

    @Test
    fun displaysSampleDay() {
        val intent = Intent(ApplicationProvider.getApplicationContext(), MainActivity::class.java)
            .putExtra("sample", true)
        ActivityScenario.launch<MainActivity>(intent).use {
            compose.onNodeWithText("Sample day").assertIsDisplayed()
            compose.onNodeWithText("Totals").assertDoesNotExist()
            compose.onNodeWithText("Friday 18 December 2026").assertIsDisplayed()
            compose.onNodeWithContentDescription("Alpha, 09:00–10:00, Architecture meeting")
                .assertIsDisplayed()
        }
    }

    @Test fun displaysClientSampleWithoutOpeningWorkingControls() {
        val intent = Intent(ApplicationProvider.getApplicationContext(), MainActivity::class.java)
            .putExtra("sample", true)
            .putExtra("clients", true)
        ActivityScenario.launch<MainActivity>(intent).use {
            compose.onNodeWithText("Sample day").assertIsDisplayed()
            compose.onNodeWithText("Totals").assertDoesNotExist()
            compose.onNodeWithContentDescription("TDA1, 09:00–10:00, Architecture meeting").assertIsDisplayed()
            compose.onNodeWithText("Alpha").assertDoesNotExist()
        }
    }

    @Test fun sampleDraftAndRedoSurviveRecreation() {
        val intent = Intent(ApplicationProvider.getApplicationContext(), MainActivity::class.java)
            .putExtra("sample", true)
            .putExtra("clients", true)
        ActivityScenario.launch<MainActivity>(intent).use { scenario ->
            val meeting = compose.onNodeWithContentDescription("TDA1, 09:00–10:00, Architecture meeting")
            meeting.performClick()
            compose.onNodeWithText("Delete").performClick()
            compose.onNodeWithContentDescription("Undo").performClick()
            meeting.performClick()
            compose.onNodeWithTag("description").performScrollTo().performTextReplacement("Draft")
            compose.onNodeWithTag("projectField").performScrollTo().performClick()
            compose.onNodeWithTag("choose-TDA2").performClick()
            compose.onNodeWithText("+ Add ticket").performScrollTo().performClick()
            compose.onNodeWithTag("ticketQuery").performTextInput("WI#0012")
            compose.onNodeWithTag("createTicket").performClick()
            compose.onNodeWithText("Done (1)").performClick()
            compose.onNodeWithContentDescription("Ticket details for WI#0012").performScrollTo().performClick()
            compose.onNodeWithTag("ticketTitle").performTextInput("Draft ticket")
            scenario.recreate()
            compose.onNodeWithTag("ticketTitle").assertTextContains("Draft ticket")
            compose.onNodeWithText("Apply").performClick()
            compose.onNodeWithContentDescription("Remove ticket WI#0012").assertExists()
            compose.onNodeWithTag("projectField").assertTextContains("TDA2")
            compose.onNodeWithTag("description").assertTextContains("Draft")
            compose.onNodeWithText("Cancel").performClick()
            meeting.assertIsDisplayed()
            compose.onNodeWithContentDescription("Redo").performClick()
            meeting.assertDoesNotExist()
        }
    }

    @Test fun totalsRetainMonthAndViewThroughRecreation() {
        val month = LocalDate.now().format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.UK))
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            compose.waitUntil(5000) { compose.onAllNodesWithText("Saved locally").fetchSemanticsNodes().isNotEmpty() }
            compose.onNodeWithContentDescription("More options").performClick()
            compose.onNodeWithText("Totals").performClick()
            compose.onNodeWithText("By project").performClick()
            compose.onNodeWithText("Current month").performClick()
            scenario.recreate()
            compose.onNodeWithText(month).assertIsDisplayed()
            compose.onNodeWithText("By project").assertIsSelected()
            compose.onNodeWithText("Close").performClick()
            compose.onNodeWithContentDescription("More options").assertIsDisplayed()
        }
    }

    @Test fun workingDateSurvivesRecreationAndPickerCancellation() {
        val format = DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", Locale.UK)
        val today = LocalDate.now()
        val yesterday = today.minusDays(1).format(format)
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            compose.onNodeWithContentDescription(today.format(format)).assertIsDisplayed()
            compose.onNodeWithText("Sample day").assertDoesNotExist()
            compose.onNodeWithContentDescription("Previous day").performClick()
            compose.onNodeWithContentDescription(yesterday).performClick()
            Espresso.pressBack()
            compose.onNodeWithContentDescription(yesterday).assertIsDisplayed()
            scenario.recreate()
            compose.onNodeWithContentDescription(yesterday).assertIsDisplayed()
            compose.onNodeWithContentDescription("Today").performClick()
            compose.onNodeWithContentDescription(today.format(format)).assertIsDisplayed()
        }
    }
}
