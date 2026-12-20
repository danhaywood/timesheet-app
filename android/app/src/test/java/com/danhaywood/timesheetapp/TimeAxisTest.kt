package com.danhaywood.timesheetapp

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TimeAxisTest {
    private val overview = TimeAxis(52.5f, 32)
    private val detail = TimeAxis(126f, 32)

    @Test
    fun roundedBoundariesIncludeTheLastHourAndKeepTheCoffeeGap() {
        assertEquals(32, overview.y(300))
        assertEquals(4022, overview.y(1440))
        assertEquals(210, overview.y(600) - overview.y(540))
        assertEquals(53, overview.y(615) - overview.y(600))
        assertEquals(52, overview.y(630) - overview.y(615))
        val (admin, beta) = SampleDay.entries.drop(2)
        assertEquals(overview.y(admin.end), overview.y(beta.start))
    }

    @Test
    fun zoomKeepsEveryPixelInItsOriginalQuarterHourWhenUnclamped() {
        for ((from, to) in listOf(detail to overview, overview to detail)) {
            for (start in SampleDay.start until SampleDay.end step SampleDay.interval) {
                val end = start + SampleDay.interval
                for (offset in from.y(start) until from.y(end)) {
                    val mapped = to.rescale(offset, from, viewport = 1)
                    assertTrue(mapped in to.y(start) until to.y(end))
                }
            }
        }
    }

    @Test
    fun zoomPreservesPositionUntilTheEndConstrainsIt() {
        assertEquals(0, detail.rescale(0, overview, 1200))
        assertEquals(210, overview.initialScroll)
        assertEquals(504, detail.rescale(overview.initialScroll, overview, 1200))
        val offset = overview.y(600) + 12
        val enlarged = detail.rescale(offset, overview, 1200)
        assertEquals(detail.y(600) + 29, enlarged)
        assertEquals(offset, overview.rescale(enlarged, detail, 1200))
        assertEquals(overview.height - 1200, overview.rescale(detail.height - 1200, detail, 1200))
        assertEquals(0, overview.rescale(900, detail, 5000))
    }

    @Test
    fun fractionalFocusFollowsTheFingersWithoutAccumulatingRoundingErrors() {
        val original = TimeAxis(105f, 32)
        val anchor = original.anchor(original.y(660) - 300, 352.5f)
        assertEquals(TimeAnchor(660, 0.5f), anchor)
        for (factor in listOf(1.25f, 3f, 0.5f, 1.75f, 1f)) {
            val target = TimeAxis(105f * factor, 32)
            val offset = anchor.scrollOn(target, 451f, 1200)
            assertEquals((target.y(660) + target.y(675)) / 2f, offset + 451f, 0.5f)
        }
        assertEquals(original.y(660) - 300, anchor.scrollOn(original, 352.5f, 1200))
    }

    @Test
    fun clampAtDayAndZoomLimitsAndStepFromIntermediateValues() {
        assertEquals(0, detail.anchor(0, 600f).scrollOn(overview, 600f, 1200))
        assertEquals(overview.height - 1200,
            detail.anchor(detail.height - 1200, 600f).scrollOn(overview, 600f, 1200))
        assertEquals(0, overview.anchor(0, 50f).scrollOn(overview, 50f, 5000))
        assertEquals(0.5f, Zoom.limit(0.2f))
        assertEquals(3f, Zoom.limit(4f))
        assertEquals(null, Zoom.smaller(0.5f))
        assertEquals(null, Zoom.larger(3f))
        assertEquals(1.5f, Zoom.larger(1.25f))
        assertEquals(1f, Zoom.smaller(1.5f))
        assertEquals(2f, Zoom.smaller(2.75f))
    }
}
