package com.danhaywood.timesheetapp

import org.junit.Assert.assertEquals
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
    fun fractionalFocusFollowsTheFingersWithoutAccumulatingRoundingErrors() {
        val original = TimeAxis(105f, 32)
        val anchor = original.anchor(original.y(660) - 300, 352.5f)
        assertEquals(TimeAnchor(660, 0.5f), anchor)
        for (factor in listOf(1.25f, 1.5f, 0.5f, 0.75f, 1f)) {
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
        assertEquals(0.25f, Zoom.limit(0.2f))
        assertEquals(1.5f, Zoom.limit(4f))
        assertEquals(null, Zoom.smaller(0.25f))
        assertEquals(null, Zoom.larger(1.5f))
        assertEquals(1.5f, Zoom.larger(1.25f))
        assertEquals(1.25f, Zoom.smaller(1.5f))
        assertEquals(0.75f, Zoom.smaller(0.93f))
    }
}
