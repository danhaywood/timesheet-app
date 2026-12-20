package com.danhaywood.timesheetapp

import org.junit.Assert.*
import org.junit.Test

class MonthlyTotalsTest {
    private fun row(project: Project, client: String?, minutes: Int) = ProjectMinutes(
        project.id.toString(), project.name, client, project.active, project.argb, minutes
    )

    @Test fun groupByClientKeepingProjectOrder() {
        val a = row(Project.Alpha, "North Star", 180)
        val b = row(Project.Beta.copy(active = false), " north  STAR ", 90)
        val c = row(Project.Gamma, "Acme", 120)
        val d = row(Project.Domestic, null, 45)
        val totals = MonthlyTotals(listOf(a, b, c, d))
        assertEquals(listOf(ClientMinutes("Acme", listOf(c)), ClientMinutes("North Star", listOf(a, b))), totals.clients)
        assertEquals(270, totals.clients.last().minutes)
        assertEquals(390, totals.clientMinutes)
        assertEquals(435, totals.recordedMinutes)
        assertEquals("7h 15m", durationLabel(totals.recordedMinutes))
    }

    @Test fun domesticIsOrdinaryAndHoursDoNotWrap() {
        val domestic = row(Project.Domestic, "Home", 1800)
        val totals = MonthlyTotals(listOf(domestic, row(Project.Admin, null, 15)))
        assertEquals("30h", durationLabel(totals.clientMinutes))
        assertEquals("30h 15m", durationLabel(totals.recordedMinutes))
        assertEquals("0m", durationLabel(MonthlyTotals(emptyList()).recordedMinutes))
        assertEquals("45m", durationLabel(45))
    }
}
