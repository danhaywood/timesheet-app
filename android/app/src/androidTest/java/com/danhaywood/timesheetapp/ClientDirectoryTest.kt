package com.danhaywood.timesheetapp

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import com.danhaywood.timesheetapp.ui.theme.TimesheetAppTheme
import java.util.UUID
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import org.junit.*
import org.junit.Assert.assertTrue

class ClientDirectoryTest {
    @get:Rule val compose = createComposeRule()
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val name = "directory-${UUID.randomUUID()}.db"
    private var db = starterDatabase(context, name)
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
        compose.onNodeWithContentDescription("More options").performClick()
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

    @Test fun clientTicketActionsPreserveDraftAndRemainIndependent() {
        start()
        compose.onNodeWithContentDescription("More options").performClick()
        compose.onNodeWithText("Projects").performClick()
        input("projectSearch", "TDA")
        tap("TDA1")
        compose.onNodeWithTag("projectTickets").assertDoesNotExist()
        dialog("Tickets · DSP").assertDoesNotExist()
        tap("Cancel")
        tap("Clients")
        tap("DSP")
        input("clientName", "Keep draft")
        fun tickets() = dialog("View all").performScrollTo().performClick()
        tickets()
        tap("Add ticket")
        compose.onNodeWithTag("newTicketNumber").performScrollTo().performClick()
        dialog("Default prefix WI# · Enter 001 for WI#001").assertExists()
        input("newTicketNumber", "0012")
        compose.onNodeWithTag("newTicketTitle").performScrollTo().performClick()
        input("newTicketTitle", "Estimate Straße")
        save("Save ticket")
        tap("Back")
        compose.onNodeWithTag("clientName").assertTextContains("Keep draft")
        tap("Cancel")
        tap("DSP")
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
        dialog("DSP").assertExists()
    }

    @Test fun longClientNameLeavesRoomForTicketInput() {
        runBlocking {
            val store = RoomDayStore(db)
            store.addClient("Large name".repeat(10))
        }
        start()
        compose.onNodeWithContentDescription("More options").performClick()
        compose.onNodeWithText("Projects").performClick()
        tap("Clients")
        input("clientSearch", "Large name")
        tap("Large name".repeat(10))
        dialog("View all").performScrollTo().performClick()
        tap("Add ticket")
        compose.onNodeWithTag("newTicketNumber").performScrollTo().performClick().performTextInput("wi#1")
        compose.onNodeWithTag("newTicketDescription").performScrollTo().assertIsDisplayed()
        dialog("Save ticket").assertIsEnabled()
        save("Save ticket")
        compose.onNodeWithTag("directorySearch").performClick().performTextInput("wi")
        dialog("WI#1").assertIsDisplayed().performClick()
        dialog("Delete ticket").performScrollTo().assertIsEnabled()
    }

    @Test fun recentTicketsUseAllProjectsAndExposeOlderTicketsThroughSearch() {
        runBlocking {
            val store = RoomDayStore(db)
            val today = screen.value.date
            val before = store.observe(today).first()
            val dsp = before.projects.first()
            val tickets = (1..11).map { Ticket(dsp.client!!.id, "WI#" + it.toString().padStart(2, '0')) }
            val entries = tickets.mapIndexed { index, ticket ->
                Allocation(dsp, 300 + index * 15, 315 + index * 15, links = setOf(TicketLink(ticket.id)))
            }
            store.saveWithTickets(before, entries, tickets)
            store.saveProject(dsp, dsp.copy(active = false))
        }
        start()
        compose.onNodeWithContentDescription("More options").performClick()
        compose.onNodeWithText("Projects").performClick()
        tap("Clients")
        tap("DSP")
        dialog("WI#01").assertDoesNotExist()
        dialog("WI#02").assertExists()
        dialog("WI#11").performScrollTo().performClick()
        dialog("Delete ticket").assertIsNotEnabled()
        tap("Back")
        input("directorySearch", "01")
        dialog("WI#01").assertExists()
    }

    @Test fun favouriteOrderInClientDetailsAndActivityPicker() {
        start()
        val timeline = screen.value
        val day = timeline.day!!
        val first = day.projects.single { it.code == "TDA1" }
        val second = day.projects.single { it.code == "TDA2" }
        compose.waitUntil(5000) { !timeline.favourites.busy }
        compose.runOnIdle { timeline.favourites.toggle(second) }
        compose.waitUntil(5000) { !timeline.favourites.busy }
        compose.runOnIdle { timeline.openProjects() }
        tap("Clients")
        tap("DSP")
        dialog("TDA1").performScrollTo()
        assertTrue(dialog("TDA2").fetchSemanticsNode().boundsInRoot.top <
            dialog("TDA1").fetchSemanticsNode().boundsInRoot.top)
        compose.runOnIdle {
            repeat(3) { timeline.backFromProjects() }
            day.editor = AllocationDraft(Allocation(first,540,600),day.entries)
        }
        compose.onNodeWithTag("projectField").performScrollTo().performClick()
        tagOrder("choose-TDA2","choose-" + day.activeProjects[1].code)
    }

    private fun tagOrder(first: String, second: String) {
        val a = compose.onNodeWithTag(first).fetchSemanticsNode().boundsInRoot
        val b = compose.onNodeWithTag(second).fetchSemanticsNode().boundsInRoot
        assertTrue(a.top < b.top)
    }

    @Test fun clientProjectsFilterAndReturnToUnsavedClient() {
        runBlocking {
            val tda2 = db.projects().projects().single { it.code == "TDA2" }
            db.projects().update(tda2.copy(active = false))
        }
        start()
        compose.onNodeWithContentDescription("More options").performClick()
        compose.onNodeWithText("Projects").performClick()
        tap("Clients")
        tap("DSP")
        dialog("TDA1").performScrollTo().assertIsDisplayed()
        dialog("TDA2").assertDoesNotExist()
        dialog("CAUSEWAY").assertDoesNotExist()
        input("clientName", "Unsaved")
        dialog("Add project").performScrollTo().performClick()
        dialog("Client · DSP").assertHasNoClickAction()
        input("projectCode", "tda2")
        tap("Save")
        dialog("That project code is already in use").assertExists()
        tap("Cancel")
        compose.onNodeWithTag("clientName").assertTextContains("Unsaved")
        dialog("Add project").performScrollTo().performClick()
        input("projectCode", "tda3")
        save("Save")
        dialog("TDA3").performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("clientName").assertTextContains("Unsaved")
        tap("Cancel")
        dialog("DSP").assertExists()
        tap("Back")
        tap("Done")
        compose.onNodeWithText("TDA3").performScrollTo().assertIsDisplayed()
    }

    @Test fun editingADifferentClientDoesNotSelectItForTheDraftProject() {
        start()
        compose.onNodeWithContentDescription("More options").performClick()
        compose.onNodeWithText("Projects").performClick()
        tap("Add project")
        input("projectCode", "TEST")
        tap("Choose client (required)")
        tap("DSP")
        tap("Client · DSP")
        compose.onNodeWithTag("editClient-HAL").performClick()
        input("clientName", "Other")
        save("Save client")
        dialog("Choose client").assertExists()
        tap("Back")
        dialog("Client · DSP").assertExists()
        tap("Client · DSP")
        compose.onNodeWithTag("editClient-DSP").performClick()
        input("clientName", "Consulting")
        save("Save client")
        tap("Back")
        dialog("Client · Consulting").assertExists()
    }

    @Test fun firstProjectInlineClientSurvivesCancellation() {
        db.clearAllTables()
        start()
        compose.onNodeWithText("Add project").performClick()
        tap("Add project")
        input("projectCode", "TDA1")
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
        compose.onNodeWithTag("projectCode").assertTextContains("TDA1")
        tap("Cancel")
        tap("Add project")
        input("projectCode", "tda1")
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
        compose.onNodeWithContentDescription("More options").performClick()
        compose.onNodeWithText("Projects").performClick()
        tap("Needs client (6)")
        input("projectSearch", "dom")
        tap("DOMESTIC")
        tap("Choose client (required)")
        tap("Home")
        save("Save")
        dialog("Needs client (5)").assertIsDisplayed()
        compose.runOnIdle { screen.value.stop() }
        db.close()
        db = starterDatabase(context, name)
        compose.runOnIdle {
            screen.value = WorkingTimeline(RoomDayStore(db), scope)
            screen.value.start()
        }
        compose.waitUntil(5000) { screen.value.editable }
        compose.onNodeWithContentDescription("More options").performClick()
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
