package timesheet.shared

import kotlin.test.*

class ActivityComparisonTest {
    private val base = BookingValues("a", "ANDROID", "DSP", BookingInterval(0,900), null, listOf("WI#1"))
    private val longer = base.copy(interval = BookingInterval(0,1800))
    private val web = base.copy(notes = "web")
    private fun compare(l: BookingValues?, s: BookingValues?) =
        ActivityComparison.compare(base, l, s, s == null, false) { it.project == "DSP" || it.ticketNumbers.isEmpty() }

    @Test fun independentAndCompetingChanges() {
        assertEquals(longer, compare(longer, base).value)
        assertEquals(longer.copy(notes = "web"), compare(longer, web).value)
        assertEquals(emptySet(), compare(web, web).overridden)
        assertEquals(setOf(BookingUnit.NOTES), compare(base.copy(notes = "local"), web).overridden)
        assertTrue(compare(longer, web.copy(origin = "WEB")).review)
        assertTrue(compare(base.copy(project = "ECP", ticketNumbers = emptyList()), web.copy(ticketNumbers = listOf("T"))).review)
    }

    @Test fun deletionRequiresEvidence() {
        assertNull(compare(null, base).value)
        assertEquals(web, compare(null, web).value)
        assertEquals(setOf(BookingUnit.EXISTENCE), compare(web, null).overridden)
        assertTrue(ActivityComparison.compare(base, web, null, false, false) { true }.review)
        assertTrue(ActivityComparison.compare(null, web, web, false, true) { true }.review)
    }

    @Test fun bothSidesFollowCompetingWebAdjustment() {
        val right = base.copy(id = "b", interval = BookingInterval(900,1800))
        val shortened = right.copy(interval = BookingInterval(1800,900), notes = "keep")
        val moved = base.copy(interval = BookingInterval(900,900))
        val pair = ActivityComparison.paired(BookingUnit.INTERVAL,
            listOf(compare(longer, moved), BookingDecision(shortened)), listOf(moved, right)) { true }
        assertEquals(listOf(moved, right.copy(notes = "keep")), pair.map { it.value })
        val transfer = ActivityComparison.paired(BookingUnit.MEMBERSHIP,
            listOf(compare(base.copy(ticketNumbers = emptyList()), web.copy(ticketNumbers = listOf("X"))),
                BookingDecision(right.copy(ticketNumbers = listOf("Y")))), listOf(web.copy(ticketNumbers = listOf("X")), right)) { true }
        assertEquals(right.ticketNumbers, transfer.last().value?.ticketNumbers)
    }
}
