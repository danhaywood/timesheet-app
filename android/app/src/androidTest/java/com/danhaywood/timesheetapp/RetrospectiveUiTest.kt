package com.danhaywood.timesheetapp

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.danhaywood.timesheetapp.ui.theme.TimesheetAppTheme
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class RetrospectiveUiTest {
    @get:Rule val compose = createComposeRule()
    private val day = TimelineDay()
    private val grid get() = compose.onNodeWithTag("timeGrid")
    private fun text(value: String) = compose.onNodeWithText(value)
    private fun node(value: String) = compose.onNodeWithContentDescription(value)
    private fun centre(target: SemanticsNodeInteraction) = target.fetchSemanticsNode().boundsInRoot.center
    private fun hour(label: String) = centre(text(label)).y
    private fun tap(y: Float) {
        val x = centre(grid).x
        compose.onRoot().performTouchInput { click(Offset(x, y)) }
    }
    private fun zoom(value: Float) {
        node("Timeline zoom").performSemanticsAction(SemanticsActions.SetProgress) { it(value) }
        compose.waitForIdle()
    }

    @Before fun start() {
        compose.setContent { TimesheetAppTheme { DailyTimeline(day = day) } }
    }

    @Test fun holdingAnEmptySlotCannotMoveANearbyBooking() {
        zoom(0.25f)
        val meeting = day.entries.first()
        val card = node(listOf(day.label(meeting.project), meeting.timeRange, meeting.description)
            .filter { it.isNotEmpty() }.joinToString(", ")).fetchSemanticsNode().boundsInRoot
        val free = Offset(card.center.x, card.top - card.height / 6)
        compose.onRoot().performTouchInput {
            down(free)
            advanceEventTime(700)
            moveTo(free - Offset(0f, card.height), 100)
            up()
        }
        compose.waitForIdle()
        assertEquals(SampleDay.entries, day.entries)
        assertFalse(day.canUndo)
    }

    @Test fun compressedTapOffersTimeOrderedChoicesWithoutChangingEntries() {
        zoom(0.25f)
        val centre = centre(node("Admin, 10:15–10:30, Email"))
        tap(centre.y)
        val free = text("10:00–10:15 · Free").assertIsDisplayed()
        val admin = text("10:15–10:30 · Admin").assertIsDisplayed()
        text("10:30–12:15 · Beta").assertIsDisplayed()
        admin.performClick()
        compose.onNodeWithTag("description").assertTextContains("Email")
        text("Cancel").performClick()
        tap(centre.y)
        free.performClick()
        text("10:00–10:15 · 15 min").assertIsDisplayed()
        tap(centre.y)
        free.performClick()
        text("Tap a project to assign").assertDoesNotExist()
        assertFalse(day.canUndo)
        assertEquals(SampleDay.entries, day.entries)
    }

    @Test fun repeatedSlotCancelsWithoutLosingRedoOrShorteningOtherTaps() {
        val undo = node("Undo")
        val redo = node("Redo")
        text("Palette ↓").assertDoesNotExist()
        undo.assertIsNotEnabled()
        redo.assertIsNotEnabled()
        val start = hour("07:00")
        val slot = (hour("08:00") - start) / 4
        fun pick(offset: Int) = tap(start + (offset + 0.5f) * slot)
        pick(0)
        text("Alpha").performTouchInput { click() }
        val changed = day.entries
        undo.performClick()
        pick(0)
        pick(0)
        text("Tap a project to assign").assertDoesNotExist()
        pick(0)
        pick(3)
        pick(2)
        text("07:00–07:45 · 45 min").assertIsDisplayed()
        pick(2)
        text("Beta").performTouchInput { click() }
        assertEquals(SampleDay.entries, day.entries)
        redo.performClick()
        assertEquals(changed, day.entries)
        redo.assertIsNotEnabled()
    }

    @Test fun freeRangeSurvivesZoomAndScrollThenAssignsOnce() {
        zoom(0.5f)
        tap(hour("07:00") + 10)
        text("07:00–07:15 · Free").performClick()
        text("Fill gap").assertDoesNotExist()
        zoom(1.5f)
        text("05:00").performScrollTo()
        tap(hour("05:00") + 20)
        text("05:00–07:15 · 135 min").assertIsDisplayed()
        zoom(1.25f)
        text("Beta").performTouchInput { click() }
        val created = day.entries.first()
        assertEquals(Allocation(Project.Beta, 300, 435, id = created.id), created)
        text("Alpha").performTouchInput { click() }
        assertEquals(9, day.entries.size)
        compose.onNodeWithContentDescription("Undo").performClick()
        assertEquals(SampleDay.entries, day.entries)
        compose.onNodeWithContentDescription("Undo").assertIsNotEnabled()
    }

    @Test fun returningToPaletteAfterExceedingTouchSlopIsNotATap() {
        tap(hour("07:00") + 20)
        val alpha = centre(text("Alpha"))
        val beta = centre(text("Beta"))
        compose.onRoot().performTouchInput {
            down(alpha)
            moveTo(beta)
            moveTo(alpha)
            up()
        }
        text("07:00–07:15 · 15 min").assertIsDisplayed()
        compose.onNodeWithContentDescription("Undo").assertIsNotEnabled()
        assertEquals(SampleDay.entries, day.entries)
    }

    @Test fun conflictCancelAndFillRequireExplicitProject() {
        compose.runOnIdle { day.save(day.entries[3].copy(end = 660)) }
        zoom(0.5f)
        val before = day.entries
        tap(hour("10:00") + 15)
        text("10:00–10:15 · Free").performClick()
        tap(hour("11:00") + 15)
        text("11:00–11:15 · Free").performClick()
        text("Overlaps Admin").assertIsDisplayed()
        text("10:00–10:15 · 15 min").assertIsDisplayed()
        text("Cancel").performClick()
        tap(hour("11:00") + 15)
        text("11:00–11:15 · Free").performClick()
        text("Fill gap").performClick()
        text("11:00–12:30 · 90 min").assertIsDisplayed()
        assertSame(before, day.entries)
        text("Gamma").performTouchInput { click() }
        assertTrue(day.entries.any { it.project == Project.Gamma && it.start == 660 && it.end == 750 })
        compose.onNodeWithContentDescription("Undo").performClick()
        assertEquals(before, day.entries)
    }

    @Test fun moveSharedBoundaryCancelThenSaveAndUndo() {
        compose.runOnIdle {
            day.save(day.entries[3].copy(start = 660))
            day.save(Allocation(Project.Alpha, 630, 660, "Planning"))
        }
        val before = day.entries
        zoom(0.5f)
        val alpha = node("Alpha, 10:30–11:00, Planning")
        alpha.performTouchInput { longClick() }
        val handle = node("Move boundary at 11:00")
        val from = centre(handle)
        val to = from + Offset(0f, (hour("12:00") - hour("11:00")) / 4)
        compose.onRoot().performTouchInput {
            down(from)
            moveTo(to)
        }
        text("10:30–11:15  ·  11:15–12:15").assertIsDisplayed()
        assertSame(before, day.entries)
        compose.onRoot().performTouchInput {
            down(1, to - Offset(100f, 0f))
            up(1)
            up(0)
        }
        assertSame(before, day.entries)
        alpha.performTouchInput { longClick() }
        compose.onRoot().performTouchInput { down(from); moveTo(to); up() }
        assertEquals(before[3].copy(end = 675), day.entries[3])
        assertEquals(before[4].copy(start = 675), day.entries[4])
        zoom(1.25f)
        compose.onNodeWithContentDescription("Undo").performClick()
        text("125%").assertIsDisplayed()
        assertEquals(before, day.entries)
        compose.onNodeWithContentDescription("Undo").assertIsEnabled()
    }

    @Test fun rightPaletteDragAndZoomUseGridBounds() {
        node("Alpha, 09:00–10:00, Architecture meeting").assertIsDisplayed()
        val from = centre(text("Gamma"))
        val focus = centre(grid)
        val y = hour("08:00")
        zoom(1.25f)
        assertEquals(focus.y + (y - focus.y) * 1.25f, hour("08:00"), 1f)
        val anchor = Offset(focus.x, hour("08:00"))
        compose.onRoot().performTouchInput {
            down(0, anchor - Offset(100f, 0f))
            down(1, anchor + Offset(100f, 0f))
            updatePointerTo(0, anchor - Offset(120f, 0f))
            updatePointerTo(1, anchor + Offset(120f, 0f))
            move()
            up(0)
            up(1)
        }
        text("150%").assertIsDisplayed()
        assertEquals(anchor.y, hour("08:00"), 1f)
        text("24:00").performScrollTo()
        assertEquals(from, centre(text("Gamma")))
        val target = Offset(focus.x, hour("24:00") - 60)
        compose.onRoot().performTouchInput { down(from); moveTo(target); up() }
        node("Gamma, 23:45–24:00").assertIsDisplayed()
        compose.onNodeWithContentDescription("Undo").performClick()
        assertEquals(SampleDay.entries, day.entries)
    }
}
