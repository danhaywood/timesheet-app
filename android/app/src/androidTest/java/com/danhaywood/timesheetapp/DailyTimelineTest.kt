package com.danhaywood.timesheetapp

import androidx.compose.ui.test.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.semantics.SemanticsActions
import com.danhaywood.timesheetapp.ui.theme.TimesheetAppTheme
import org.junit.Assert.assertEquals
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
    private fun select(label: String) = compose.onNodeWithContentDescription(label).performClick()

    @Before
    fun showDay() {
        compose.setContent { TimesheetAppTheme { DailyTimeline() } }
    }

    private fun centreMorning() {
        // Centre the coffee break boundary so the full Admin slot fits even at 300%.
        val dy = bounds(meeting).bottom - bounds(grid).center.y
        grid.performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, dy) }
        compose.waitForIdle()
    }

    @Test
    fun coffeeAndAdminKeepTheirSlotsAcrossTheZoomRange() {
        centreMorning()
        select("Zoom out")
        compose.onNodeWithContentDescription("Zoom out").assertIsNotEnabled()
        for (percent in listOf(50, 100, 150, 200, 300)) {
            if (percent > 50) select("Zoom in")
            compose.onNodeWithText("$percent%").assertIsDisplayed()
            val email = bounds(admin.assertIsDisplayed())
            val beta = bounds(compose.onNodeWithContentDescription("Beta, 10:30–12:15, Development"))
            assertEquals(email.height, email.top - bounds(meeting).bottom, 1f)
            assertEquals(email.bottom, beta.top, 0f)
        }
        compose.onNodeWithContentDescription("Zoom in").assertIsNotEnabled()
    }

    @Test
    fun pinchFollowsMovingFingersThenStepsAndResets() {
        centreMorning()
        val palette = Project.entries.map { bounds(compose.onNodeWithText(it.name)) }
        val before = bounds(meeting)
        val focus = before.center - bounds(grid).topLeft
        grid.performTouchInput {
            down(0, focus - Offset(80f, 0f))
            down(1, focus + Offset(80f, 0f))
            moveTo(1, focus + Offset(150f, 0f))
        }
        compose.waitForIdle()
        grid.performTouchInput {
            updatePointerTo(0, focus + Offset(-100f, 60f))
            updatePointerTo(1, focus + Offset(100f, 60f))
            move()
            up(1)
            up(0)
        }
        compose.onNodeWithText("125%").assertIsDisplayed()
        compose.onNodeWithTag("description").assertDoesNotExist()
        assertEquals(before.center.y + 60, bounds(meeting).center.y, 1f)
        assertEquals(before.height * 1.25f, bounds(meeting).height, 1f)
        val centre = bounds(grid).center.y
        val offset = bounds(meeting).bottom - centre
        select("Zoom in")
        assertEquals(centre + offset * 1.5f / 1.25f, bounds(meeting).bottom, 1f)
        compose.onNodeWithText("150%").assertIsDisplayed()
        val y = bounds(meeting).bottom
        val local = y - bounds(grid).top
        grid.performTouchInput { doubleClick(Offset(42f, local)) }
        compose.onNodeWithText("100%").assertIsDisplayed()
        assertEquals(y, bounds(meeting).bottom, 1f)
        compose.onNodeWithText("24:00").performScrollTo().assertIsDisplayed()
        select("Zoom out")
        compose.onNodeWithText("24:00").assertIsDisplayed()
        assertEquals(palette, Project.entries.map { bounds(compose.onNodeWithText(it.name)) })
        compose.onNodeWithText("05:00").performScrollTo().assertIsDisplayed()
    }
}
