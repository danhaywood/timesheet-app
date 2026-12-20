package com.danhaywood.timesheetapp

import java.time.LocalDate

internal object SampleDay {
    val date: LocalDate = LocalDate.of(2026, 12, 18)

    val entries = listOf(
        Allocation(Project.Gamma, 8 * 60 + 15, 9 * 60, "Development"),
        Allocation(Project.Alpha, 9 * 60, 10 * 60, "Architecture meeting"),
        Allocation(Project.Admin, 10 * 60 + 15, 10 * 60 + 30, "Email"),
        Allocation(Project.Beta, 10 * 60 + 30, 12 * 60 + 15, "Development"),
        Allocation(Project.Domestic, 12 * 60 + 30, 13 * 60, "Errand"),
        Allocation(Project.Delta, 13 * 60, 14 * 60, "Review"),
        Allocation(Project.Beta, 14 * 60, 15 * 60, "Client meeting"),
        Allocation(Project.Alpha, 15 * 60, 17 * 60 + 45, "Development")
    )
}
