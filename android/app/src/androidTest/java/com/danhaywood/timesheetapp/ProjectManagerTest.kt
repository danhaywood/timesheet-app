package com.danhaywood.timesheetapp

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.Density
import com.danhaywood.timesheetapp.ui.theme.TimesheetAppTheme
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class ProjectManagerTest {
    @get:Rule val compose = createComposeRule()
    private val acme = Client(name = "Acme")
    private var projects = Project.entries
    private var entries = emptyList<Allocation>()
    private var activityWrites = 0
    private var fail = false
    private var attempts = mutableListOf<UUID>()
    private val store = object : DayStore, ProjectStore {
        override fun observe(date: LocalDate) = flowOf(DaySnapshot(date, projects, entries, listOf(acme)))
        override suspend fun save(before: DaySnapshot, next: List<Allocation>) {
            activityWrites++
            entries = next
        }
        override suspend fun saveProject(before: Project?, next: Project) {
            attempts.add(next.id)
            check(!fail)
            projects = if (before == null) projects + next else projects.map { if (it == before) next else it }
            entries = entries.map { if (it.project == before) it.copy(project = next) else it }
        }
    }
    private val screen = WorkingTimeline(store, CoroutineScope(Dispatchers.Main.immediate))

    private fun start(fontScale: Float = 1f) {
        compose.runOnUiThread { screen.start() }
        compose.setContent {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale)) {
                TimesheetAppTheme { WorkingDay(Modifier, screen) }
            }
        }
    }

    private fun text(name: String) = compose.onNodeWithText(name)
    private fun tag(name: String) = compose.onNodeWithTag(name)
    private fun dialog(name: String) = compose.onNode(hasText(name) and hasAnyAncestor(isDialog()))
    private fun centre(node: SemanticsNodeInteraction) = node.fetchSemanticsNode().boundsInRoot.center

    @get:Rule val folder = org.junit.rules.TemporaryFolder()

    @Test fun failedStarPreservesOrderAndAllowsRetry() {
        val directory = folder.root.resolve("private")
        val timeline = WorkingTimeline(store, CoroutineScope(Dispatchers.Main.immediate),
            favouriteStore = ProjectFavourites(directory.resolve("stars")))
        compose.runOnUiThread { timeline.start() }
        compose.setContent { TimesheetAppTheme { WorkingDay(Modifier,timeline) } }
        compose.waitUntil(5000) { timeline.editable && !timeline.favourites.busy }
        compose.runOnIdle { timeline.openProjects() }
        tag("projectSearch").performTextReplacement("gam")
        compose.onNodeWithContentDescription("Add GAMMA to favourites").performClick()
        compose.waitUntil(5000) { timeline.favourites.failure != null }
        dialog("Couldn’t save favourite for GAMMA").assertIsDisplayed()
        assertEquals(Project.Admin,timeline.day!!.activeProjects.first())
        assertTrue(directory.mkdir())
        dialog("Retry").performClick()
        compose.waitUntil(5000) { !timeline.favourites.busy }
        compose.onNodeWithContentDescription("Remove GAMMA from favourites").assertIsOn()
        dialog("Done").performClick()
        assertEquals(Project.Gamma,timeline.day!!.activeProjects.first())
        assertEquals(0,activityWrites)
    }

    @Test fun starSearchResultWithoutEditingAndKeepHistory() {
        start(1.35f)
        compose.runOnIdle {
            val day = screen.day!!
            assertEquals(listOf("ADMIN","ALPHA","BETA","DELTA","DOMESTIC","GAMMA"),day.activeProjects.map { it.code })
            assertNull(day.save(Allocation(Project.Alpha,540,600)))
        }
        compose.waitUntil(5000) { screen.day!!.canUndo }
        val day = screen.day!!
        val writes = activityWrites
        text("GAMMA").performScrollTo()
        compose.onNodeWithContentDescription("More options").performClick()
        text("Projects").performClick()
        tag("projectSearch").performTextReplacement("gam")
        val star = compose.onNodeWithContentDescription("Add GAMMA to favourites")
        star.assertIsOff().assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp).performClick()
        compose.waitUntil(5000) { !screen.favourites.busy }
        compose.onNodeWithContentDescription("Remove GAMMA from favourites").assertIsOn()
        tag("projectCode").assertDoesNotExist()
        dialog("Done").performClick()
        text("GAMMA").assertIsDisplayed()
        assertTrue(centre(text("GAMMA")).y < centre(text("ADMIN")).y)
        compose.runOnIdle {
            assertSame(day,screen.day)
            assertEquals(Project.Gamma,day.activeProjects.first())
            assertEquals(1,day.activeProjects.count { it == Project.Gamma })
            assertEquals(writes,activityWrites)
            assertTrue(day.canUndo)
            assertTrue(attempts.isEmpty())
        }
        compose.onNodeWithContentDescription("Undo").performClick()
        compose.waitUntil(5000) { screen.day!!.canRedo }
        compose.onNodeWithContentDescription("Redo").performClick()
        compose.waitUntil(5000) { screen.day!!.canUndo }
        assertEquals(Project.Alpha,entries.single().project)
        compose.onNodeWithContentDescription("More options").performClick()
        text("Projects").performClick()
        compose.onNodeWithContentDescription("Remove GAMMA from favourites").performClick()
        compose.waitUntil(5000) { !screen.favourites.busy }
        dialog("Done").performClick()
        assertEquals(Project.Admin,day.activeProjects.first())
    }

    @Test fun interruptedPaletteHoldDoesNotOpenEditor() {
        start()
        val start = centre(text("ALPHA"))
        compose.onRoot().performTouchInput {
            down(start)
            down(1, start - Offset(100f, 0f))
            advanceEventTime(700)
            up(1)
            up()
        }
        tag("projectCode").assertDoesNotExist()
        assertTrue(entries.isEmpty())
    }

    @Test fun paletteDoubleTapOpensExactProjectWithoutAssigningPendingTime() {
        projects = listOf("TDA1", "TDA2").map { Project.Alpha.copy(id = UUID.randomUUID(), name = it, code = it, client = acme) }
        start()
        val target = Offset(centre(tag("timeGrid")).x, centre(text("07:00")).y + 25)
        compose.onRoot().performTouchInput { click(target) }
        text("TDA2").performTouchInput { doubleClick() }
        tag("projectCode").assertTextContains("Project code · TDA2")
        tag("projectName").assertDoesNotExist()
        tag("projectDescription").performScrollTo().performTextReplacement("Cancelled")
        dialog("Cancel").performClick()
        tag("projectSearch").assertDoesNotExist()
        assertTrue(entries.isEmpty())
        assertNull(projects.last().description)
        text("TDA2").performSemanticsAction(SemanticsActions.OnLongClick)
        tag("projectDescription").performScrollTo().performTextReplacement("Saved")
        dialog("Save").performClick()
        tag("projectSearch").assertDoesNotExist()
        assertEquals("Saved", projects.last().description)
        assertNull(projects.first().description)
        assertTrue(entries.isEmpty())
        assertEquals(0, activityWrites)
    }

    @Test fun holdingDoesNothingThenOneTapAssignsOnce() {
        start()
        val target = Offset(centre(tag("timeGrid")).x, centre(text("07:00")).y + 25)
        compose.onRoot().performTouchInput { click(target) }
        text("ALPHA").performTouchInput { longClick() }
        tag("projectCode").assertDoesNotExist()
        assertEquals(0, activityWrites)
        text("ALPHA").performTouchInput { click() }
        compose.waitUntil(3000) { activityWrites > 0 }
        compose.runOnIdle {
            assertEquals(1, activityWrites)
            assertEquals(Project.Alpha, entries.single().project)
        }
    }

    @Test fun onlyTheCompletedTapBeforeAPaletteScrollAssignsTime() {
        projects = List(30) { Project.Alpha.copy(id = UUID.randomUUID(), code = "P${it.toString().padStart(2, '0')}", client = acme) }
        start()
        val target = Offset(centre(tag("timeGrid")).x, centre(text("07:00")).y + 25)
        compose.onRoot().performTouchInput { click(target) }
        val tile = centre(text("P02"))
        compose.onRoot().performTouchInput {
            down(tile)
            moveBy(Offset(0f, 100f))
            up()
        }
        assertEquals(0, activityWrites)
        compose.onRoot().performTouchInput {
            click(tile)
            advanceEventTime(100)
            down(tile)
            moveBy(Offset(0f, -100f))
            up()
        }
        compose.waitUntil(3000) { activityWrites > 0 }
        tag("projectCode").assertDoesNotExist()
        compose.runOnIdle {
            assertEquals(1, activityWrites)
            assertEquals(projects[2], entries.single().project)
        }
    }

    @Test fun differentProjectsDoNotMakeADoubleTap() {
        start()
        val alpha = centre(text("ALPHA"))
        val beta = centre(text("BETA"))
        compose.onRoot().performTouchInput {
            click(alpha)
            advanceEventTime(100)
            click(beta)
        }
        tag("projectCode").assertDoesNotExist()
        text("BETA").performTouchInput {
            advanceEventTime(500)
            doubleClick()
        }
        tag("projectCode").assertTextContains("Project code · BETA")
        assertEquals(0, activityWrites)
    }

    @Test fun descriptionSearchShowsBothDescriptionAndClient() {
        projects = listOf(Project.Alpha.copy(client = acme, description = "North"))
        start()
        compose.onNodeWithContentDescription("More options").performClick()
        text("Projects").performClick()
        tag("projectSearch").performTextReplacement("nor")
        dialog("Client · Acme").assertIsDisplayed()
        dialog("North").assertIsDisplayed()
    }

    @Test fun selectInactiveClientCancelRetryAndKeep() {
        projects = listOf(Project.Alpha, Project.Beta.copy(active = false, client = acme))
        start()
        compose.onNodeWithContentDescription("More options").performClick()
        text("Projects").performClick()
        dialog("ALPHA").performClick()
        tag("projectClient").performClick()
        tag("clientSearch").performTextReplacement("ac")
        dialog("Acme").performClick()
        tag("projectClient").assertTextContains("Client · Acme")
        dialog("Cancel").performClick()
        assertNull(projects.first().client)
        dialog("ALPHA").performClick()
        tag("projectClient").performClick()
        dialog("Acme").performClick()
        fail = true
        dialog("Save").performClick()
        assertNull(projects.first().client)
        fail = false
        dialog("Save").performClick()
        dialog("ALPHA").performClick()
        tag("projectClient").assertTextContains("Client · Acme").assertHasNoClickAction()
        dialog("Cancel").performClick()
        assertEquals(acme, projects.first().client)
    }

    @Test fun createSearchRetryAndCancel() {
        start()
        compose.onNodeWithContentDescription("More options").performClick()
        text("Projects").performClick()
        dialog("Add project").performClick()
        tag("projectCode").performTextReplacement(" beta ")
        tag("projectCode").assertTextContains(" BETA ")
        dialog("Save").performClick()
        dialog("That project code is already in use").assertIsDisplayed()
        tag("projectCode").performScrollTo().performTextReplacement("brl")
        dialog("Save").performClick()
        dialog("Choose or add a client").assertIsDisplayed()
        tag("projectClient").performClick()
        dialog("Acme").performClick()
        dialog("Colour · #4772E8").performScrollTo().performClick()
        tag("colourWheel").performTouchInput { click(center) }
        tag("rgb").performScrollTo().performTextReplacement("#GG0000")
        dialog("Use colour").assertIsNotEnabled()
        tag("rgb").performTextReplacement("#da526c")
        dialog("Use colour").performClick()
        dialog("Colour · #DA526C").assertExists()
        tag("projectDescription").performScrollTo().performTextReplacement("North")
        fail = true
        dialog("Save").performClick()
        dialog("Couldn’t save project. Try saving again.").assertIsDisplayed()
        fail = false
        dialog("Save").performClick()
        tag("projectSearch").performTextReplacement("north")
        dialog("BRL").performClick()
        tag("projectDescription").performScrollTo().performTextReplacement("Cancel me")
        dialog("Cancel").performClick()
        dialog("Done").performClick()
        assertEquals(2, attempts.size)
        assertEquals(attempts.first(), attempts.last())
        assertEquals("BRL", projects.last().name)
        assertEquals("BRL", projects.last().code)
        assertEquals(listOf("ADMIN","ALPHA","BETA","BRL","DELTA","DOMESTIC","GAMMA"),
            screen.day!!.activeProjects.map { it.code })
        assertEquals(Project.Admin.argb, projects.last().argb)
        assertEquals("North", projects.last().description)
    }

    @Test fun inactiveAssignmentEmptyPaletteAndReactivation() {
        projects = listOf(Project.Alpha.copy(client = acme))
        entries = listOf(Allocation(projects.single(), 420, 450))
        start()
        repeat(2) { compose.onNodeWithContentDescription("Zoom in").performClick() }
        compose.onNodeWithContentDescription("More options").performClick()
        text("Projects").performClick()
        dialog("ALPHA").performClick()
        tag("projectActive").performScrollTo().performClick()
        dialog("Save").performClick()
        dialog("Done").performClick()
        text("150%").assertIsDisplayed()
        compose.onNodeWithContentDescription("ALPHA, 07:00–07:30").performClick()
        dialog("ALPHA (inactive)").assertIsDisplayed()
        tag("description").performScrollTo().performTextReplacement("Review")
        dialog("Save").performClick()
        text("Add project").performClick()
        dialog("ALPHA").performClick()
        tag("projectActive").performScrollTo().performClick()
        dialog("Save").performClick()
        dialog("Done").performClick()
        text("ALPHA").assertIsDisplayed()
        compose.onNodeWithContentDescription("Undo").performClick()
        assertTrue(entries.single().description.isEmpty())
        assertTrue(entries.single().project.active)
    }

    @Test fun paletteFillAndLabelContrastInBothThemes() {
        val dark = mutableStateOf(false)
        val day = TimelineDay(emptyList())
        compose.setContent { TimesheetAppTheme(darkTheme = dark.value) { DailyTimeline(day = day) } }
        for (theme in listOf(false, true)) {
            compose.runOnIdle { dark.value = theme }
            val cell = text("Alpha").assertHeightIsAtLeast(56.dp)
            val image = cell.captureToImage().toPixelMap()
            val fill = image[image.width - 8, image.height / 2]
            assertEquals(Project.Alpha.color, fill)
            val layouts = mutableListOf<TextLayoutResult>()
            compose.onNodeWithText("Alpha", useUnmergedTree = true)
                .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
            val ink = layouts.single().layoutInput.style.color.luminance()
            val bg = fill.luminance()
            assertTrue((maxOf(ink, bg) + 0.05f) / (minOf(ink, bg) + 0.05f) >= 4.5f)
        }
    }

    @Test fun reachLastLongNameByTapAndDrag() {
        projects = (1..20).map { Project.Alpha.copy(id = UUID.randomUUID(), code = "LONG PROJECT NUMBER $it") }
        start(1.4f)
        val finalProject = projects.maxBy { it.code }
        val last = text(finalProject.code)
        val grid = tag("timeGrid")
        last.performScrollTo().assertIsDisplayed()
        val target = Offset(centre(grid).x, centre(text("07:00")).y + 25)
        compose.onRoot().performTouchInput { click(target) }
        last.performTouchInput { click() }
        compose.waitUntil(3000) { entries.isNotEmpty() }
        assertEquals(finalProject, entries.single().project)
        compose.onNodeWithContentDescription("Undo").performClick()
        last.performScrollTo().assertIsDisplayed()
        val start = centre(last)
        val end = Offset(centre(grid).x, centre(text("07:00")).y + 25)
        compose.onRoot().performTouchInput { down(start); moveTo(end); up() }
        assertEquals(finalProject, entries.single().project)
    }
}
