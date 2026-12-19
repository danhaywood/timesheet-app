package com.danhaywood.timesheetapp

import androidx.compose.ui.graphics.Color
import java.time.LocalDate
import java.time.LocalTime
import java.util.UUID

internal enum class Project(val color: Color) {
    Alpha(Color(0xFF4772E8)),
    Beta(Color(0xFF009579)),
    Gamma(Color(0xFFE18A19)),
    Delta(Color(0xFF9153D6)),
    Admin(Color(0xFFDA526C)),
    Domestic(Color(0xFF64778C))
}

internal data class Allocation(
    val project: Project,
    val start: Int,
    val end: Int,
    val description: String = "",
    val id: UUID = UUID.randomUUID()
) {
    val timeRange get() = "${time(start)}–${time(end)}"
}

// Invalid drag previews can cross midnight before the user releases them.
internal fun time(minutes: Int): String {
    val clock = LocalTime.MIDNIGHT.plusMinutes(minutes.toLong())
    return when {
        minutes < 0 -> "$clock (−1d)"
        minutes == 24 * 60 -> "24:00"
        minutes > 24 * 60 -> "$clock (+1d)"
        else -> clock.toString()
    }
}

internal object SampleDay {
    val date: LocalDate = LocalDate.of(2026, 12, 18)
    const val start = 5 * 60
    const val coreStart = 6 * 60
    const val coreEnd = 19 * 60
    const val end = 24 * 60
    const val interval = 15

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
