package com.danhaywood.timesheetapp

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import com.danhaywood.timesheetapp.ui.theme.TimesheetAppTheme
import java.util.UUID
import kotlinx.coroutines.*
import org.junit.*

class ClientDirectoryTest {
    @get:Rule val compose = createComposeRule()
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val name = "directory-${UUID.randomUUID()}.db"
    private var db = TimesheetDatabase.open(context, name)
    private val scope = CoroutineScope(Dispatchers.Main.immediate)
    private val screen = mutableStateOf(WorkingTimeline(RoomDayStore(db), scope))

    @After fun cleanup() {
        scope.cancel()
        db.close()
        context.deleteDatabase(name)
    }

    private fun start() {
        compose.setContent { TimesheetAppTheme { WorkingDay(Modifier, screen.value) } }
        compose.runOnUiThread { screen.value.start() }
        compose.waitUntil(5000) { screen.value.editable }
    }

    private fun dialog(label: String) = compose.onNode(hasText(label) and hasAnyAncestor(isDialog()))
    private fun tap(label: String) { dialog(label).performClick() }
    private fun input(tag: String, value: String) { compose.onNodeWithTag(tag).performTextReplacement(value) }
    private fun save(label: String) {
        tap(label)
        compose.waitUntil(5000) { screen.value.manager?.saving == false }
    }

    @Test fun changeAndClearPrefixInClientEditor() {
        start()
        compose.onNodeWithText("Projects").performClick()
        tap("Clients")
        tap("DSP")
        compose.onNodeWithTag("clientTicketPrefix").assertTextContains("WI#")
        input("clientTicketPrefix", "ab-")
        save("Save client")
        tap("DSP")
        compose.onNodeWithTag("clientTicketPrefix").assertTextContains("AB-")
        input("clientTicketPrefix", "")
        save("Save client")
        tap("DSP")
        compose.onNodeWithTag("clientTicketPrefix").assertTextContains("")
    }

    @Test fun sharedTicketsDoNotCommitOrDiscardProjectDraft() {
        start()
        compose.onNodeWithText("Projects").performClick()
        tap("TDA1")
        compose.onNodeWithTag("projectDescription").performScrollTo().performClick()
        input("projectDescription", "Keep draft")
        fun tickets() = compose.onNodeWithTag("projectTickets").performScrollTo().performClick()
        tickets()
        tap("Add ticket")
        compose.onNodeWithTag("newTicketNumber").performScrollTo().performClick()
        dialog("Default prefix WI# · Enter 001 for WI#001").assertExists()
        input("newTicketNumber", "0012")
        compose.onNodeWithTag("newTicketTitle").performScrollTo().performClick()
        input("newTicketTitle", "Estimate Straße")
        save("Save ticket")
        tap("Back")
        compose.onNodeWithTag("projectDescription").assertTextContains("Keep draft")
        tap("Cancel")
        tap("TDA2")
        tickets()
        tap("Add ticket")
        input("newTicketNumber", "WI#0012")
        dialog("Save ticket").assertIsNotEnabled()
        tap("Cancel")
        input("directorySearch", "straße")
        tap("WI#0012")
        dialog("Estimate Straße").assertExists()
        dialog("Delete ticket").performScrollTo()
        save("Delete ticket")
        dialog("No tickets found").assertExists()
        tap("Back")
        tap("Cancel")
        tap("TDA1")
        compose.onNodeWithTag("projectDescription").assertTextContains("")
    }

    @Test fun longClientNameLeavesRoomForTicketInput() {
        runBlocking {
            val store = RoomDayStore(db)
            val client = store.addClient("Large name".repeat(10))
            store.saveProject(null, Project.Alpha.copy(name = "LONG", client = client))
        }
        start()
        compose.onNodeWithText("Projects").performClick()
        input("projectSearch", "lon")
        tap("LONG")
        compose.onNodeWithTag("projectTickets").performScrollTo().performClick()
        tap("Add ticket")
        compose.onNodeWithTag("newTicketNumber").performScrollTo().performClick().performTextInput("wi#1")
        compose.onNodeWithTag("newTicketDescription").performScrollTo().assertIsDisplayed()
        dialog("Save ticket").assertIsEnabled()
        save("Save ticket")
        compose.onNodeWithTag("directorySearch").performClick().performTextInput("wi")
        dialog("WI#1").assertIsDisplayed().performClick()
        dialog("Delete ticket").performScrollTo().assertIsEnabled()
    }

    @Test fun firstProjectInlineClientSurvivesCancellation() {
        db.clearAllTables()
        start()
        compose.onNodeWithText("Add project").performClick()
        tap("Add project")
        input("projectName", "TDA1")
        tap("Save")
        dialog("Choose or add a client").assertIsDisplayed()
        tap("Choose client (required)")
        tap("Add client")
        tap("Save client")
        dialog("Enter a client name").assertIsDisplayed()
        input("clientName", "DSP")
        input("clientCode", "dsp-main")
        save("Save client")
        dialog("Client · DSP").assertIsDisplayed()
        compose.onNodeWithTag("projectName").assertTextContains("TDA1")
        tap("Cancel")
        tap("Add project")
        input("projectName", "tda1")
        tap("Choose client (required)")
        tap("DSP")
        save("Save")
        tap("TDA1")
        compose.onNodeWithTag("projectClient").assertTextContains("Client · DSP").assertHasNoClickAction()
        tap("Cancel")
        tap("Clients")
        tap("DSP")
        dialog("Remove client").assertIsNotEnabled()
        dialog("Client code · DSP-MAIN").assertExists()
        input("clientName", "DSP Consulting")
        tap("Include in client totals")
        save("Save client")
        tap("Back")
        dialog("Client · DSP Consulting").assertIsDisplayed()
        tap("Done")
        compose.onNodeWithText("TDA1").assertIsDisplayed()
    }

    @Test fun resumeLegacyAssignmentsAfterReopeningDatabase() {
        runBlocking {
            db.seedLegacy()
            RoomDayStore(db).addClient("Home")
        }
        start()
        compose.onNodeWithText("Projects").performClick()
        tap("Needs client (6)")
        input("projectSearch", "dom")
        tap("Domestic")
        tap("Choose client (required)")
        tap("Home")
        save("Save")
        dialog("Needs client (5)").assertIsDisplayed()
        compose.runOnIdle { screen.value.stop() }
        db.close()
        db = TimesheetDatabase.open(context, name)
        compose.runOnIdle {
            screen.value = WorkingTimeline(RoomDayStore(db), scope)
            screen.value.start()
        }
        compose.waitUntil(5000) { screen.value.editable }
        compose.onNodeWithText("Projects").performClick()
        tap("Needs client (5)")
        input("projectSearch", "dom")
        dialog("No matching projects").assertIsDisplayed()
        tap("Needs client (5)")
        input("projectSearch", "dom")
        dialog("Client · Home").assertIsDisplayed()
        tap("DOMESTIC")
        compose.onNodeWithTag("projectClient").assertHasNoClickAction()
    }
}
