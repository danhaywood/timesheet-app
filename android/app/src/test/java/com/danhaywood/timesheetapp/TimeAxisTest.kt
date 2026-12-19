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
}
