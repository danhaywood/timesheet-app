package com.danhaywood.timesheetapp

import java.time.LocalDate
import java.util.UUID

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

    /** A separate in-memory example, independent of the working database. */
    fun clientDay(): TimelineDay {
        val projects = buildList {
            for ((name, labels) in starterProjects) {
                val client = Client(name = name, included = name != "Home", ticketPolicy = if (name == "DSP") "ITEMISED" else "OPTIONAL")
                for (label in labels) {
                    val colour = Project.entries[size % Project.entries.size].argb
                    add(Project(UUID.randomUUID(), label, colour, client = client))
                }
            }
        }
        val byName = projects.associateBy { it.name }
        val examples = listOf(
            Allocation(byName.getValue("BA-CS (INCIDENTS)"), 495, 540, "Incident triage"),
            Allocation(byName.getValue("TDA1"), 540, 600, "Architecture meeting"),
            Allocation(byName.getValue("HAL ADMIN"), 615, 630, "Email"),
            Allocation(byName.getValue("BA-CP-EINVFR"), 630, 735, "Invoice validation"),
            Allocation(byName.getValue("DOMESTIC"), 750, 780, "Errand"),
            Allocation(byName.getValue("CAUSEWAY"), 780, 840, "Review"),
            Allocation(byName.getValue("BA_CM (ADM)"), 840, 900, "Client meeting"),
            Allocation(byName.getValue("TDA2"), 900, 1065, "Development")
        )
        return TimelineDay(examples, projects)
    }
}
