package com.danhaywood.timesheetapp

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.semantics.SemanticsActions
import com.danhaywood.timesheetapp.ui.theme.TimesheetAppTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class DailyTimelineTest {
    @get:Rule
    val compose = createComposeRule()

    private val grid get() = compose.onNodeWithTag("timeGrid")
    private val meeting get() = compose.onNodeWithContentDescription("Alpha, 09:00–10:00, Architecture meeting")
    private val admin get() = compose.onNodeWithContentDescription("Admin, 10:15–10:30, Email")
    private fun bounds(node: SemanticsNodeInteraction) = node.fetchSemanticsNode().boundsInRoot
    private fun select(label: String) = compose.onNodeWithText(label).performClick()

    @Before
    fun showDay() {
        compose.setContent { TimesheetAppTheme { DailyTimeline() } }
    }

    @Test
    fun coffeeAndAdminEachOccupyOneSlotAtBothScales() {
        val distance = bounds(meeting).height * 2
        grid.performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, distance) }
        compose.waitForIdle()
        val initial = bounds(admin).height
        for (label in listOf("Detail", "Overview")) {
            select(label)
            val hour = bounds(meeting)
            val email = bounds(admin.assertIsDisplayed())
            val beta = bounds(compose.onNodeWithContentDescription("Beta, 10:30–12:15, Development"))
            assertEquals(hour.height / 4, email.height, 1f)
            assertEquals(email.height, email.top - hour.bottom, 1f)
            assertEquals(email.bottom, beta.top, 0f)
            if (label == "Detail") assertTrue(email.height > initial)
            else assertEquals(initial, email.height, 0f)
        }
    }

    @Test
    fun scaleKeepsTheTopTimeAndPaletteStaysFixed() {
        val palette = Project.entries.map { bounds(compose.onNodeWithText(it.name)) }
        // A full hour avoids extrapolating from one rounded quarter-hour.
        val slot = bounds(meeting).height / 4
        grid.performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, slot * 10) }
        compose.waitForIdle()
        val before = bounds(admin)
        assertTrue(before.top < bounds(grid).top + 9 * slot)
        select("Detail")
        val gridTop = bounds(grid).top
        val after = bounds(admin)
        val enlarged = bounds(meeting).height / 4
        assertEquals((before.top - gridTop) / slot, (after.top - gridTop) / enlarged, 0.05f)
        compose.onNodeWithText("18:00").performScrollTo().assertIsDisplayed()
        compose.onNodeWithContentDescription("Alpha, 15:00–17:45, Development").assertIsDisplayed()
        select("Overview")
        compose.onNodeWithText("24:00").performScrollTo().assertIsDisplayed()
        assertEquals(palette, Project.entries.map { bounds(compose.onNodeWithText(it.name)) })
        compose.onNodeWithText("05:00").performScrollTo().assertIsDisplayed()
        admin.assertIsDisplayed()
    }
}
