package com.danhaywood.timesheetapp

import java.time.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.*
import org.junit.Test

class MonthlyReportTest {
    @Test fun periodIsIndependentOfSelectedDayAndReopeningResetsIt() {
        var clock = Clock.fixed(Instant.parse("2027-01-10T10:00:00Z"), ZoneOffset.UTC)
        val store = object : DayStore, MonthlyStore {
            override fun observe(date: LocalDate) = flowOf(DaySnapshot(date, Project.entries, emptyList()))
            override fun totals(month: YearMonth) = flowOf(emptyList<ProjectMinutes>())
            override suspend fun save(before: DaySnapshot, next: List<Allocation>) = error("Unexpected save")
        }
        val screen = WorkingTimeline(store, CoroutineScope(Dispatchers.Unconfined)) { clock }
        screen.start()
        val selected = LocalDate.of(2026, 10, 15)
        screen.select(selected)
        screen.openTotals()
        val report = screen.report!!
        assertEquals(YearMonth.of(2026, 12), report.month)
        assertTrue(report.byClient)
        report.byClient = false
        report.currentMonth()
        assertEquals(YearMonth.of(2027, 1), report.month)
        screen.select(screen.today)
        screen.stop()
        clock = Clock.offset(clock, Duration.ofDays(32))
        screen.start()
        assertSame(report, screen.report)
        assertFalse(report.byClient)
        assertEquals(YearMonth.of(2027, 1), report.month)
        report.currentMonth()
        assertEquals(YearMonth.of(2027, 2), report.month)
        screen.closeTotals()
        assertEquals(selected, screen.date)
        screen.openTotals()
        assertEquals(YearMonth.of(2027, 1), screen.report!!.month)
        assertTrue(screen.report!!.byClient)
    }
}
