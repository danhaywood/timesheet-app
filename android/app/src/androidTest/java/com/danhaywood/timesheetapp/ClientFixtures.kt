package com.danhaywood.timesheetapp

// Simulate unresolved rows from earlier installations for timeline regression tests.
internal suspend fun TimesheetDatabase.seedLegacy() {
    Project.entries.forEachIndexed { index, project ->
        projects().insert(ProjectRow(project.id.toString(), project.name, project.argb, index,
            true, project.name.nameKey(), null))
    }
}

internal suspend fun RoomDayStore.addClient(name: String, included: Boolean = true) =
    Client(name = name, included = included).also { saveClient(null, it) }

internal suspend fun RoomDayStore.createClientFixture(): Map<String, Project> {
    val catalogue = mapOf(
        "DSP" to listOf("TDA1", "TDA2"),
        "ECP" to listOf("BA-CM (maint)", "BA-CM (admin)", "BA-CP-EINVFR", "BA-CP-GRANim",
            "BA-CS (incidents)", "BA-M-ESTUIX", "DP-CM-PFMAIN", "DP-CP-UPGDT"),
        "Home" to listOf("Domestic"),
        "HAL" to listOf("HAL admin", "Causeway")
    )
    return buildMap {
        for ((name, projects) in catalogue) {
            val client = addClient(name, included = name != "Home")
            for (label in projects) {
                val colour = Project.entries[size % Project.entries.size].argb
                val project = Project(java.util.UUID.randomUUID(), label, colour, client = client)
                saveProject(null, project)
                put(label, project)
            }
        }
    }
}
