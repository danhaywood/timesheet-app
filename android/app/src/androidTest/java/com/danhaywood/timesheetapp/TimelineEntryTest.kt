package com.danhaywood.timesheetapp

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.danhaywood.timesheetapp.ui.theme.TimesheetAppTheme
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class TimelineEntryTest {
    @get:Rule val compose = createComposeRule()
    private val day = TimelineDay()
    private fun node(label: String) = compose.onNodeWithContentDescription(label)
    private fun text(label: String) = compose.onNodeWithText(label)
    private val admin get() = node("Admin, 10:15–10:30, Email")
    private val domestic get() = node("Domestic, 12:30–13:00, Errand")
    private val meeting get() = node("Alpha, 09:00–10:00, Architecture meeting")
    private fun bounds(node: SemanticsNodeInteraction) = node.fetchSemanticsNode().boundsInRoot
    private fun centre(node: SemanticsNodeInteraction) = bounds(node).center

    @Before
    fun start() {
        compose.setContent { TimesheetAppTheme { DailyTimeline(day = day) } }
    }

    private fun drag(from: Offset, to: Offset, hold: Boolean = false) {
        compose.onRoot().performTouchInput {
            down(from)
            if (hold) advanceEventTime(700)
            moveTo(to, 100)
            up()
        }
        compose.waitForIdle()
    }

    private fun resize(label: String, dy: Float) {
        val handle = centre(node(label))
        drag(handle, handle + Offset(0f, dy))
    }

    @Test
    fun heldResizeScrollsDownAndMoveScrollsUpUntilCancelled() {
        compose.runOnIdle {
            day.entries.forEach(day::delete)
            assertNull(day.save(Allocation(Project.Beta, 420, 450)))
        }
        val card = node("Beta, 07:00–07:30")
        card.performTouchInput { longClick() }
        val grid = bounds(compose.onNodeWithTag("timeGrid"))
        val handle = centre(node("Adjust end"))
        val slotHeight = bounds(card).height / 2
        val edge = grid.bottomCenter - Offset(0f, 5f)
        val extraSlots = (edge.y - handle.y) / slotHeight
        compose.mainClock.autoAdvance = false
        try {
            compose.onRoot().performTouchInput { down(handle); moveTo(edge) }
            compose.mainClock.advanceTimeBy(800)
            compose.onRoot().performTouchInput { up() }
            compose.mainClock.advanceTimeBy(100)
            val saved = day.entries.single()
            assertTrue(saved.end > 450 + (extraSlots + 1) * 15)
            node("Adjust end").assertDoesNotExist()
            val top = grid.topCenter + Offset(0f, 5f)
            compose.onRoot().performTouchInput {
                down(grid.center)
                advanceEventTime(700)
                moveTo(top)
            }
            compose.mainClock.advanceTimeBy(1200)
            compose.onRoot().performTouchInput { cancel() }
            compose.mainClock.advanceTimeBy(100)
            text("06:00").assertIsDisplayed()
            assertEquals(saved, day.entries.single())
        } finally {
            compose.mainClock.autoAdvance = true
        }
        compose.runOnIdle { day.undo() }
        card.assertIsDisplayed()
    }

    @Test
    fun draggingALongEntryPastMidnightPreservesTheDay() {
        repeat(2) { node("Zoom out").performClick() }
        compose.runOnIdle {
            day.entries.forEach(day::delete)
            assertNull(day.save(Allocation(Project.Beta, 300, 1440)))
        }
        text("24:00").performScrollTo()
        val card = node("Beta, 05:00–24:00")
        val original = day.entries
        val x = centre(card).x
        val from = Offset(x, centre(text("20:00")).y)
        val to = Offset(x, centre(text("21:00")).y)
        compose.onRoot().performTouchInput {
            down(from)
            advanceEventTime(700)
            moveTo(to, 100)
        }
        text("06:00–01:00 (+1d)  ·  Outside 05:00–24:00").assertIsDisplayed()
        compose.onRoot().performTouchInput { up() }
        text("Outside 05:00–24:00").assertIsDisplayed()
        card.assertIsDisplayed()
        assertSame(original, day.entries)
    }

    @Test
    fun opensAtCoreStartAndAllowsEarlyWorkAcrossBothScales() {
        text("100%").assertIsDisplayed()
        text("06:00").assertIsDisplayed()
        text("05:00").assertIsNotDisplayed()
        repeat(2) { node("Zoom in").performClick() }
        text("05:00").performScrollTo().assertIsDisplayed()
        val start = centre(text("05:00")).y
        val slot = (centre(text("06:00")).y - start) / 4
        val x = centre(compose.onNodeWithTag("timeGrid")).x
        drag(centre(text("Alpha")), Offset(x, start + slot / 2))
        node("Alpha, 05:00–05:15").assertIsDisplayed()
        resize("Adjust end", 4 * slot)
        node("Alpha, 05:00–06:15").assertIsDisplayed()
        node("Adjust start").assertDoesNotExist()
        node("Adjust end").assertDoesNotExist()
        node("Reset zoom").performClick()
        node("Alpha, 05:00–06:15").assertIsDisplayed()
        assertEquals(300, day.entries.first().start)
        assertEquals(375, day.entries.first().end)
    }

    @Test
    fun steepPaletteDragReachesTheLastSlot() {
        text("24:00").performScrollTo()
        val start = centre(text("Gamma"))
        val end = centre(text("24:00")).y
        val target = Offset(centre(compose.onNodeWithTag("timeGrid")).x, end - (end - centre(text("23:00")).y) / 8)
        compose.onRoot().performTouchInput {
            down(start)
            moveTo(start + Offset(-1f, 80f))
            moveTo(target)
            up()
        }
        node("Gamma, 23:45–24:00").assertIsDisplayed()
        assertEquals(1440, day.entries.last().end)
    }

    @Test
    fun scrollCreateRejectAndResizeBothEnds() {
        repeat(2) { node("Zoom in").performClick() }
        text("12:00").performScrollTo()
        compose.waitForIdle()
        val hour = centre(text("12:00")).y - centre(text("11:00")).y
        val slot = hour / 4
        val initial = day.entries
        val beta = node("Beta, 10:30–12:15, Development")
        val start = centre(beta)
        compose.onRoot().performTouchInput {
            swipe(start, start - Offset(0f, hour * 1.1f), 1400)
        }
        compose.waitForIdle()
        assertEquals(initial, day.entries)
        val gap = bounds(domestic.assertIsDisplayed()).topCenter - Offset(0f, slot / 2)
        drag(centre(text("Alpha")), gap)
        val created = node("Alpha, 12:15–12:30").assertIsDisplayed()
        val alpha = day.entries.single { it.start == 735 }
        assertEquals(Project.Alpha, alpha.project)
        assertEquals(750, alpha.end)
        assertEquals(9, day.entries.size)

        val before = day.entries
        resize("Adjust end", slot)
        text("Overlaps Domestic").assertIsDisplayed()
        assertEquals(before, day.entries)
        created.assertIsDisplayed()
        domestic.performTouchInput { longClick() }
        resize("Adjust start", slot)
        node("Domestic, 12:45–13:00, Errand").assertIsDisplayed()
        assertEquals(765, day.entries.single { it.project == Project.Domestic }.start)
        created.performTouchInput { longClick() }
        resize("Adjust end", slot)
        node("Alpha, 12:15–12:45").assertIsDisplayed()
        assertEquals(alpha.copy(end = 765), day.entries.single { it.id == alpha.id })
        assertEquals(9, day.entries.size)
        node("Reset zoom").performClick()
        node("Alpha, 12:15–12:45").assertIsDisplayed()
        assertEquals(initial, TimelineDay().entries)
    }

    @Test
    fun holdSignalsMoveBeforeDraggingAndReleaseShowsResizeHandles() {
        repeat(2) { node("Zoom out").performClick() }
        val original = day.entries
        val start = centre(admin)
        compose.onRoot().performTouchInput { down(start) }
        compose.mainClock.advanceTimeBy(700)
        val hint = text("Drag to move · Release to resize")
        hint.assertIsDisplayed()
        node("Adjust start").assertDoesNotExist()
        node("Adjust end").assertDoesNotExist()
        compose.onRoot().performTouchInput { up() }
        hint.assertDoesNotExist()
        node("Adjust start").assertIsDisplayed()
        node("Adjust end").assertIsDisplayed()
        assertSame(original, day.entries)
    }

    @Test
    fun previewCancelRejectAndMovePastOccupiedTime() {
        repeat(2) { node("Zoom out").performClick() }
        val original = day.entries
        val start = centre(admin)
        val gap = bounds(domestic).topCenter - Offset(0f, bounds(meeting).height / 8)
        drag(centre(text("Alpha")), centre(meeting))
        text("Overlaps Alpha").assertIsDisplayed()
        drag(start, centre(meeting), hold = true)
        text("Overlaps Alpha").assertIsDisplayed()
        assertEquals(original, day.entries)
        compose.onRoot().performTouchInput {
            down(start)
            advanceEventTime(700)
            moveTo(gap, 100)
        }
        text("12:15–12:30  ·  Admin").assertIsDisplayed()
        assertEquals(original, day.entries)
        compose.onRoot().performTouchInput { cancel() }
        text("12:15–12:30  ·  Admin").assertDoesNotExist()
        text("Drag to move · Release to resize").assertDoesNotExist()
        drag(start, centre(text("Delta")), hold = true)
        assertEquals(original, day.entries)
        drag(start, gap, hold = true)
        node("Admin, 12:15–12:30, Email").assertIsDisplayed()
        assertEquals(original[2].copy(start = 735, end = 750), day.entries[3])
        assertEquals(8, day.entries.size)
    }

    @Test
    fun editCancelDeleteAndUndo() {
        repeat(2) { node("Zoom out").performClick() }
        val original = day.entries
        admin.performTouchInput { click() }
        text("10:15–10:30 · Admin").performClick()
        compose.onNodeWithTag("description").performScrollTo().performTextReplacement("Discard")
        text("Cancel").performClick()
        assertEquals(original, day.entries)
        admin.performTouchInput { click() }
        text("10:15–10:30 · Admin").performClick()
        compose.onNodeWithTag("projectField").performScrollTo().performClick()
        compose.onNodeWithTag("choose-Gamma").performScrollTo().performClick()
        compose.onNodeWithTag("description").performScrollTo().performTextReplacement("Follow-up")
        text("Save").performClick()
        val updated = node("Gamma, 10:15–10:30, Follow-up").assertIsDisplayed()
        val edited = original[2].copy(project = Project.Gamma, description = "Follow-up")
        assertEquals(edited, day.entries[2])
        updated.performTouchInput { click() }
        text("10:15–10:30 · Gamma").performClick()
        compose.onNodeWithTag("description").performScrollTo().performTextReplacement("Discard this")
        text("Delete").performClick()
        updated.assertDoesNotExist()
        assertEquals(original - original[2], day.entries)
        compose.onNodeWithContentDescription("Undo").performClick()
        assertEquals(edited, day.entries[2])
        compose.onNodeWithContentDescription("Undo").performClick()
        assertEquals(original, day.entries)
        node("Redo").performClick()
        assertEquals(edited, day.entries[2])
        node("Redo").performClick()
        text("Deleted · Undo to restore").assertIsDisplayed()
        updated.assertDoesNotExist()
    }

    @Test
    fun secondTouchCancelsPaletteAndMovePreviews() {
        repeat(2) { node("Zoom out").performClick() }
        val original = day.entries
        val gap = bounds(domestic).topCenter - Offset(0f, bounds(meeting).height / 8)
        for (palette in listOf(true, false)) {
            val start = if (palette) centre(text("Alpha")) else centre(admin)
            compose.onRoot().performTouchInput {
                down(start)
                advanceEventTime(700)
                moveTo(gap, 100)
            }
            text("12:15–12:30  ·  " + if (palette) "Alpha" else "Admin").assertIsDisplayed()
            compose.onRoot().performTouchInput {
                down(1, gap - Offset(0f, 120f))
                moveTo(1, gap - Offset(0f, 240f))
                up(0)
                up(1)
            }
            assertSame(original, day.entries)
            text(if (palette) "50%" else "100%").assertIsDisplayed()
            compose.onNodeWithTag("description").assertDoesNotExist()
        }
    }

    @Test
    fun touchingHeaderDuringPaletteDropCancelsBothActions() {
        repeat(2) { node("Zoom out").performClick() }
        val original = day.entries
        val start = centre(text("Alpha"))
        val plus = centre(node("Zoom in"))
        val gap = bounds(domestic).topCenter - Offset(0f, bounds(meeting).height / 8)
        compose.onRoot().performTouchInput {
            down(start)
            moveTo(gap)
            down(1, plus)
            up(1)
            up(0)
        }
        text("50%").assertIsDisplayed()
        assertSame(original, day.entries)
    }
}
