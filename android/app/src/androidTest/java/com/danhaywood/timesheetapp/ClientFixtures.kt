package com.danhaywood.timesheetapp

// Simulate unresolved rows from earlier installations for timeline regression tests.
internal suspend fun TimesheetDatabase.seedLegacy() {
    clearAllTables()
    Project.entries.forEachIndexed { index, project ->
        projects().insert(ProjectRow(project.id.toString(), project.name, project.argb, index,
            true, project.name.nameKey(), null))
    }
}

internal suspend fun RoomDayStore.addClient(name: String, included: Boolean = true) =
    Client(name = name, included = included).also { saveClient(null, it) }

internal fun starterDatabase(context: android.content.Context, name: String) =
    TimesheetDatabase.builder(context, name).addCallback(starterCallback).build()
