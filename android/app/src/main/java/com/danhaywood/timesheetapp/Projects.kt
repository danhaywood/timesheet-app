package com.danhaywood.timesheetapp

import java.util.Locale

internal fun String.displayName() = buildString {
    for (char in this@displayName.trim()) {
        if (!char.isWhitespace()) append(char)
        else if (lastOrNull() != ' ') append(' ')
    }
}

internal fun String.nameKey() = displayName().lowercase(Locale.ROOT)

internal fun Project.normalised() =
    copy(code = code.ifBlank { name }.displayName().uppercase(), name = name.displayName().uppercase(Locale.ROOT), description = description?.takeUnless { it.isBlank() })

internal enum class CatalogueField { ProjectName, Client, ClientName, TicketPrefix, RemoveClient, Form }

internal class CatalogueError(val message: String, val field: CatalogueField)

internal fun Project.problem(projects: List<Project>): CatalogueError? {
    val current = projects.find { it.id == id }
    if (current?.client != null && current.client.id != client?.id)
        return CatalogueError("A project's client is permanent", CatalogueField.Client)
    if (current != null && current.code != code)
        return CatalogueError("Project code is permanent", CatalogueField.ProjectName)
    val display = name.displayName().uppercase(Locale.ROOT)
    if (display.length > 100)
        return CatalogueError("Use at most 100 characters for the project code", CatalogueField.ProjectName)
    val key = display.nameKey()
    if (key.isEmpty())
        return CatalogueError("Enter a project name", CatalogueField.ProjectName)
    if (projects.any { it.id != id && it.name.uppercase(Locale.ROOT).nameKey() == key })
        return CatalogueError("That project name is already in use", CatalogueField.ProjectName)
    if (code.length !in 1..100 || code != code.displayName().uppercase() ||
        projects.any { it.id != id && it.code == code })
        return CatalogueError("Choose a unique project code", CatalogueField.ProjectName)
    return null
}

internal fun List<Project>.matching(query: String): List<Project> {
    val key = query.nameKey()
    val codeKey = query.uppercase(Locale.ROOT).nameKey()
    return filter { project ->
        codeKey in project.code.nameKey() || codeKey in project.name.uppercase(Locale.ROOT).nameKey() || key in project.description.orEmpty().nameKey()
    }
}

internal interface ProjectStore {
    suspend fun saveProject(before: Project?, next: Project)
}
