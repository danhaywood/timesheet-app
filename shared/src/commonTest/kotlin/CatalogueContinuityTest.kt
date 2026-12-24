package timesheet.shared

import kotlin.test.*
import timesheet.shared.CatalogueDecision.*

class CatalogueContinuityTest {
    @Test fun compareWithoutChangingPendingWork() {
        val origin = "https://mini.example.ts.net"
        fun id(i: Int) = "00000000-0000-0000-0000-00000000000$i"
        val snapshot = CatalogueIdentity(origin, id(1), id(2), id(3))
        fun compare(owner: String = id(1), dataset: String? = id(2), restore: String? = id(3), stale: Boolean = false) =
            snapshot.compareBaseline(origin, owner, dataset, restore, stale)
        assertEquals(CONFIRM_FIRST_ASSOCIATION, compare(dataset = null, restore = null))
        assertEquals(REVIEW, compare(dataset = null, restore = null, stale = true))
        assertEquals(RECONNECT, compare(owner = id(4)))
        assertEquals(RECONNECT, compare(dataset = id(4)))
        assertEquals(REVIEW, compare(restore = id(4)))
        assertEquals(REVIEW, compare(stale = true))
        assertEquals(READY, compare())
    }
}
