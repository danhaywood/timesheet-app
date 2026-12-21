package com.danhaywood.timesheetapp

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.danhaywood.timesheetapp.ui.theme.TimesheetAppTheme
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class TicketEditorTest {
    @get:Rule val compose = createComposeRule()
    private val sample = SampleDay.clientDay()
    private val first = Allocation(sample.projects[0], 420, 450, "Review")
    private val second = Allocation(sample.projects[1], 450, 510)
    private val day = TimelineDay(listOf(first, second), sample.projects)

    private fun open() {
        day.editor = AllocationDraft(first, day.entries)
        compose.setContent { TimesheetAppTheme { DailyTimeline(day = day) } }
    }

    private fun text(label: String) = compose.onNodeWithText(label)
    private fun action(label: String) = compose.onNodeWithContentDescription(label)
    private fun tag(label: String) = compose.onNodeWithTag(label)
    private fun add(vararg numbers: String) {
        text("+ Add ticket").performScrollTo().performClick()
        for (number in numbers) {
            tag("ticketQuery").performTextReplacement(number)
            tag("createTicket").performClick()
        }
        text("Done (${numbers.size})").performClick()
    }

    @Test fun createShareAndRestoreThreeTickets() {
        open()
        add("wi#001", "Wi#002", "WI#003")
        action("Ticket details for WI#001").performScrollTo().performClick()
        tag("ticketTitle").performScrollTo().performTextInput("Design")
        tag("ticketDescription").performScrollTo().performTextInput("Draft spec")
        text("Apply").performClick()
        text("Save").performClick()
        val linked = day.entries.first()
        assertEquals(3, linked.links.size)
        assertEquals("Review", linked.description)
        val card = action("TDA1, 07:00–07:30, Review, WI#001, WI#002, WI#003")
        card.assertExists()
        action("TDA2, 07:30–08:30").performClick()
        action("Add recent ticket WI#001").performScrollTo().performClick()
        text("Save").performClick()
        assertEquals(linked.links.first().ticketId, day.entries.last().links.single().ticketId)
        card.performClick()
        for (number in listOf("WI#001", "WI#002", "WI#003")) {
            action("Remove ticket $number").performScrollTo().performClick()
        }
        text("Save").performClick()
        assertEquals(first, day.entries.first())
        action("Undo").performClick()
        assertEquals(linked, day.entries.first())
        action("Redo").performClick()
        assertEquals(first, day.entries.first())
        assertEquals("Design", day.book.tickets.getValue(day.entries.last().links.single().ticketId).title)
    }

    @Test fun differentClientRequiresExplicitRemovalAndCancelDoesNotCreate() {
        open()
        add("PF-123")
        tag("projectField").performScrollTo().performClick()
        tag("choose-BA_CM (ADM)").performScrollTo().performClick()
        text("Save").assertIsNotEnabled()
        action("Remove ticket PF-123, other client").performScrollTo().performClick()
        text("Save").assertIsEnabled()
        add("PF-123")
        text("Cancel").performClick()
        assertTrue(day.book.tickets.isEmpty())
        assertFalse(day.canUndo)
    }

    @Test fun enlargedTicketChipsRemainReachableAfterBackAtMinimumZoom() {
        open()
        add("WI#1234567", "PROPER-786")
        action("Ticket details for WI#1234567").performScrollTo().assertIsDisplayed().performClick()
        tag("ticketTitle").performScrollTo().performTextInput("Not applied")
        androidx.test.platform.app.InstrumentationRegistry.getInstrumentation()
            .sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK)
        compose.waitForIdle()
        if (compose.onAllNodesWithTag("ticketTitle").fetchSemanticsNodes().isNotEmpty()) {
            androidx.test.platform.app.InstrumentationRegistry.getInstrumentation()
                .sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK)
        }
        action("Remove ticket PROPER-786").performScrollTo().assertIsDisplayed()
        text("Save").assertIsDisplayed().performClick()
        assertTrue(day.book.tickets.values.all { it.title.isEmpty() })
        repeat(3) { action("Zoom out").performClick() }
        action("TDA1, 07:00–07:30, Review, WI#1234567, PROPER-786").assertExists()
    }

    @Test fun uppercaseExpansionKeepsCursorAndShowsLengthError() {
        open()
        text("+ Add ticket").performScrollTo().performClick()
        val query = tag("ticketQuery")
        query.performTextReplacement("ß#001")
        query.assertTextContains("SS#001")
        query.performTextInput("a")
        query.assertTextContains("SS#001A")
        query.performTextReplacement("a".repeat(254) + "ß")
        text("Use at most 255 characters for a ticket number.").assertIsDisplayed()
        tag("createTicket").assertDoesNotExist()
    }

    @Test fun searchByTitleAndMatchOriginalSpelling() {
        val item = Ticket(first.project.client!!.id, "PF-123", "Estimate Straße")
        day.save(first.copy(links = setOf(TicketLink(item.id))), listOf(item))
        day.undo()
        open()
        text("+ Add ticket").performScrollTo().performClick()
        tag("ticketQuery").performTextInput(" pf-123 ")
        tag("ticketQuery").assertTextContains(" PF-123 ")
        tag("createTicket").assertDoesNotExist()
        tag("ticketQuery").performTextReplacement("straße")
        tag("ticketQuery").assertTextContains("STRASSE")
        tag("pick-PF-123").performClick()
        text("Done (1)").performClick()
        action("Ticket details for PF-123").assertExists()
        text("Save").performClick()
        assertEquals(item.id, day.entries.first().links.single().ticketId)
    }
}
