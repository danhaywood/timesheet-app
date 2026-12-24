package com.danhaywood.timesheetapp

import java.time.LocalDate
import kotlinx.coroutines.*
import org.junit.Assert.*
import org.junit.Test

class WeekPreviewTest {
    private val binding = Binding("https://mini.example.ts.net", "00000000-0000-0000-0000-000000000001")
    private val monday = LocalDate.parse("2026-12-14")
    private val sunday = monday.plusDays(6)
    private val sample = javaClass.getResource("/mobile.response.json")!!.readText()
    private fun reply(body: String = sample) = MobileReply(200, body.toByteArray())
    private suspend fun WeekPreview.ready() = withTimeout(5000) {
        while (cached == null && failure == null) delay(5)
    }

    @Test fun repeatCompareRefreshAndChangeWeek() = runBlocking {
        var calls = 0
        var response = reply()
        val preview = WeekPreview(this, { listOf(binding.ownerId) }) { calls++; response }
        preview.show(monday)
        assertFalse(preview.server)
        preview.bind(binding)
        preview.show(sunday)
        preview.show(monday)
        preview.ready()
        val week = requireNotNull(preview.cached)
        assertEquals(monday, week.monday)
        assertTrue(week.activities(monday).isEmpty())
        val activities = week.activities(sunday)
        assertEquals("WI#001", activities.first { it.onGrid }.tickets)
        assertEquals("TDA1", activities.first { it.onGrid }.project.code)
        assertEquals("23:45–24:00", activities.last { it.onGrid }.period)
        assertEquals("45m", activities.single { !it.onGrid }.duration)
        preview.local()
        preview.show(sunday)
        assertSame(week, preview.cached)
        assertEquals(1, calls)
        response = MobileReply(403)
        preview.show(sunday, refresh = true)
        preview.ready()
        assertNull(preview.cached)
        assertEquals(CheckFailure.Denied, preview.failure)
        response = reply()
        preview.show(monday, refresh = true)
        preview.ready()
        assertNotSame(week, preview.cached)
        preview.show(sunday.plusDays(1))
        preview.ready()
        assertEquals(CheckFailure.Invalid, preview.failure)
        assertEquals(4, calls)
    }

    @Test fun refuseMismatchedReferencesAndPartialData() = runBlocking {
        var ids = listOf(binding.ownerId.dropLast(1) + "2")
        var calls = 0
        val preview = WeekPreview(this, { ids }) { calls++; reply(sample.dropLast(10)) }
        preview.bind(binding)
        preview.show(monday)
        preview.ready()
        assertEquals(0, calls)
        assertEquals(CheckFailure.Invalid, preview.failure)
        ids = emptyList()
        preview.show(monday, true)
        preview.ready()
        assertEquals(1, calls)
        assertNull(preview.cached)
        assertEquals(CheckFailure.Invalid, preview.failure)
    }

    @Test fun lateResponsesCannotRestorePreview() = runBlocking {
        for (disconnect in listOf(true, false)) {
            val started = CompletableDeferred<Unit>()
            val release = CompletableDeferred<Unit>()
            val preview = WeekPreview(this, { emptyList() }) {
                started.complete(Unit)
                withContext(NonCancellable) { release.await() }
                reply()
            }
            preview.bind(binding)
            preview.show(monday)
            withTimeout(5000) { started.await() }
            if (disconnect) preview.bind(null) else preview.local()
            release.complete(Unit)
            coroutineContext.job.children.toList().joinAll()
            assertFalse(preview.server)
            assertNull(preview.cached)
        }
    }
}
