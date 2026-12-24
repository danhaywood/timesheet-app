package com.danhaywood.timesheetapp

import org.junit.Assert.*
import org.junit.Test
import com.danhaywood.timesheetapp.ActivityOrigin.*

class BookingLanesTest {
    @Test fun prioritySurvivesCorrectionAndReload() {
        val capture = Allocation(Project.Alpha, 600, 660)
        val row = AllocationRow(capture.id.toString(), "p", "2026-12-24", 600, 660, "web correction")
        val earlier = Booking("a", 540, 630, WEB)
        val later = Booking("b", 630, 690, IMPORT)
        val isolated = Booking("c", 690, 720, IMPORT)
        val local = bookingLanes(listOf(earlier, capture.booking(), later, isolated))
        assertEquals(local, bookingLanes(listOf(isolated, later, row.booking()!!, earlier)))
        assertEquals(listOf(1,0,1,0), local.values.map { it.index })
        assertEquals(listOf(2,2,2,1), local.values.map { it.count })
    }

    @Test fun tiesAndNestedBookingsKeepTheirLane() {
        val nested = Booking("d", 315, 330, ANDROID)
        val day = listOf(Booking("b", 285, 360, ANDROID), Booking("a", 285, 360, ANDROID),
            Booking("0", 285, 360, WEB), nested, nested.copy(id = "e", start = 330, end = 345))
        val lanes = bookingLanes(day)
        assertEquals(lanes, bookingLanes(day.reversed()))
        assertEquals(BookingLane(0,4), lanes["a"])
        assertEquals(BookingLane(3,4), lanes["d"])
        assertEquals(lanes["d"], lanes["e"])
        assertEquals(4, lanes.values.toSet().size)
    }

    @Test fun edgeTargetsStayInsideTheGrid() {
        val lane = BookingLane(2,3)
        for (x in 192 until 240) assertTrue(lane.hit(x.toFloat(), 25f, 240, 10, 20, 30, 48f))
        assertFalse(lane.hit(191f, 25f, 240, 10, 20, 30, 48f))
        assertFalse(lane.hit(215f, 25f, 240, 10, 20, 30, 0f))
        assertTrue(lane.hit(235f, 25f, 240, 10, 20, 30, 0f))
    }

    @Test fun widthsDependOnlyOnGroupAndAvailableSpace() {
        for (width in listOf(240, 480)) {
            val lane = BookingLane(1,3)
            assertEquals(width / 3, lane.edge(1,width))
            assertEquals(width - 16, lane.edge(1,width,8))
            assertEquals(width, lane.edge(3,width,8))
            assertEquals(width, BookingLane(0,1).edge(1,width,8))
        }
    }
}
