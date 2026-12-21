package com.danhaywood.timesheetapp

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import com.danhaywood.timesheetapp.ui.theme.TimesheetAppTheme
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class AllocationEditorTest {
    @get:Rule val compose = createComposeRule()
    private val projects = SampleDay.clientDay().projects
    private val entry = Allocation(projects.first(), 600, 660)
    private val day = TimelineDay(listOf(entry.copy(start = 540, end = 570, id = java.util.UUID.randomUUID()),
        entry, Allocation(projects.last(), 720, 735)), projects)

    private fun open(scale: Float = 1f) {
        day.editor = AllocationDraft(entry, day.entries)
        compose.setContent {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, scale)) {
                TimesheetAppTheme { DailyTimeline(day = day) }
            }
        }
    }

    @Test fun allEcpNamesFitBeforeAndAfterSelection() {
        open()
        for (name in starterProjects.getValue("ECP")) {
            val field = compose.onNodeWithTag("projectField").performScrollTo().performClick()
            val option = compose.onNodeWithTag("choose-$name").performScrollTo()
            repeat(2) {
                val target = if (it == 0) option else field
                val results = mutableListOf<TextLayoutResult>()
                target.assertTextContains(name)
                    .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(results) }
                assertEquals(name, 1, results.single().lineCount)
                val layout = results.single()
                assertFalse(name, layout.isLineEllipsized(0))
                assertEquals(name, name.length, layout.getLineEnd(0, visibleEnd = true))
                assertTrue(name, layout.getLineRight(0) <= layout.size.width)
                assertTrue(name, layout.getLineBottom(0) <= layout.size.height)
                if (it == 0) option.performClick()
            }
        }
    }

    @Test fun backDismissesOnlyProjectMenuAndKeepsDraft() {
        open()
        compose.onNodeWithTag("description").performScrollTo().performTextInput("Draft")
        compose.onNodeWithTag("projectField").performScrollTo()
            .assert(SemanticsMatcher.keyIsDefined(SemanticsActions.RequestFocus)).performClick()
        compose.onNodeWithTag("choose-${entry.project.name}").assertIsSelected()
        androidx.test.platform.app.InstrumentationRegistry.getInstrumentation()
            .sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK)
        compose.onNodeWithTag("choose-${entry.project.name}").assertDoesNotExist()
        compose.onNodeWithTag("description").assertTextContains("Draft")
        compose.onNodeWithText("Cancel").performClick()
        assertEquals(entry, day.entries[1])
        assertFalse(day.canUndo)
    }

    @Test fun enlargedMenuAndFieldKeepFullNames() {
        open(2f)
        val name = "BA-CS (INCIDENTS)"
        val field = compose.onNodeWithTag("projectField").performScrollTo().performClick()
        val option = compose.onNodeWithTag("choose-$name").performScrollTo()
        for (node in listOf(option, field)) {
            val results = mutableListOf<TextLayoutResult>()
            node.assertTextContains(name).performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(results) }
            val label = results.single()
            // The semantics paragraph spans the available width even when the label is narrower.
            // Check each rendered line against the actual text box.
            for (line in 0 until label.lineCount) {
                assertFalse(label.isLineEllipsized(line))
                assertTrue(label.getLineLeft(line) >= 0f)
                assertTrue(label.getLineRight(line) <= label.size.width)
                assertTrue(label.getLineBottom(line) <= label.size.height)
            }
            assertEquals(name.length, label.getLineEnd(label.lineCount - 1, visibleEnd = true))
            if (node === option) node.performClick()
        }
        compose.onNodeWithText("Cancel").assertIsDisplayed()
        compose.onNodeWithText("Save").assertIsDisplayed()
    }

    @Test fun sliderChangesDraftOnlyAndCancelRestoresBothEnds() {
        open()
        compose.onNodeWithTag("timeRange").performTouchInput {
            swipe(androidx.compose.ui.geometry.Offset(width * 0.22f, center.y),
                androidx.compose.ui.geometry.Offset(0f, center.y), 500)
        }
        compose.runOnIdle {
            assertEquals(570, day.editor!!.value.start)
            assertEquals(entry, day.entries[1])
        }
        compose.onNodeWithText("Cancel").performClick()
        assertEquals(entry, day.entries[1])
        assertFalse(day.canUndo)
    }

    @Test fun independentControlsAndOneSaveAtLargeText() {
        open(1.5f)
        fun adjust(label: String) = compose.onNodeWithContentDescription(label).performScrollTo().performClick()
        adjust("Start 15 minutes earlier")
        repeat(2) { adjust("End 15 minutes later") }
        compose.onNodeWithText("09:45–11:30 · 1h 45m").assertIsDisplayed()
        compose.onNodeWithTag("projectField").performScrollTo().performClick()
        compose.onNodeWithTag("choose-CAUSEWAY").performScrollTo().performClick()
        compose.onNodeWithTag("description").performScrollTo().performTextInput("Design")
        compose.onNodeWithText("Save").performClick()
        assertEquals(entry.copy(start = 585, end = 690, project = projects.single { it.name == "CAUSEWAY" },
            description = "Design"), day.entries[1])
        compose.onNodeWithContentDescription("Undo").performClick()
        assertEquals(entry, day.entries[1])
        assertFalse(day.canUndo)
    }
}
