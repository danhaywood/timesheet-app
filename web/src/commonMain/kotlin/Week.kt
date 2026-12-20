package timesheet

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.plus

fun LocalDate.days(count: Int) = plus(count, DateTimeUnit.DAY)
fun LocalDate.monday() = days(1 - dayOfWeek.isoDayNumber)

enum class Project(val argb: Long) {
    Alpha(0xFF4772E8), Beta(0xFF009579), Gamma(0xFFE18A19),
    Delta(0xFF9153D6), Admin(0xFF64778C), Domestic(0xFFDE5773)
}

data class Activity(val project: Project, val start: Int, val end: Int) {
    val minutes get() = end - start
}

data class Day(val date: LocalDate, val activities: List<Activity>) {
    val minutes = activities.sumOf { it.minutes }
}

class SampleCalendar(today: LocalDate) {
    private val monday = today.monday()
    private val entries = mapOf(
        monday to listOf(Activity(Project.Alpha, 540, 660), Activity(Project.Beta, 720, 810),
            Activity(Project.Admin, 900, 960)),
        monday.days(1) to listOf(Activity(Project.Beta, 510, 600), Activity(Project.Delta, 630, 750),
            Activity(Project.Alpha, 840, 990)),
        monday.days(2) to listOf(Activity(Project.Gamma, 570, 720), Activity(Project.Alpha, 780, 900)),
        monday.days(3) to listOf(Activity(Project.Alpha, 540, 630), Activity(Project.Admin, 660, 720),
            Activity(Project.Beta, 795, 945)),
        monday.days(4) to listOf(Activity(Project.Delta, 540, 720), Activity(Project.Gamma, 840, 930)),
        monday.days(5) to listOf(Activity(Project.Domestic, 600, 690))
    )

    fun week(day: LocalDate): List<Day> {
        val start = day.monday()
        return List(7) { index ->
            val date = start.days(index)
            Day(date, entries[date].orEmpty())
        }
    }
}

fun duration(minutes: Int) = when {
    minutes == 0 -> "0h"
    minutes % 60 == 0 -> "${minutes / 60}h"
    else -> "${minutes / 60}h ${minutes % 60}m"
}

fun clock(minutes: Int) = (minutes / 60).toString().padStart(2, '0') +
    ":" + (minutes % 60).toString().padStart(2, '0')
