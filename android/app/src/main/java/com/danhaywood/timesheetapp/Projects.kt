package com.danhaywood.timesheetapp

import java.util.Locale

internal fun String.displayName() = buildString {
    for (char in this@displayName.trim()) {
        if (!char.isWhitespace()) append(char)
        else if (lastOrNull() != ' ') append(' ')
    }
}

internal fun String.nameKey() = displayName().lowercase(Locale.ROOT)

// Keep names only for compatibility with existing Room and exchange records.
internal fun Project.normalised(original: Project? = null): Project {
    val cleaned = code.displayName().uppercase(Locale.ROOT)
    return copy(code = cleaned, name = original?.name ?: cleaned,
        description = description?.takeUnless { it.isBlank() })
}

internal enum class CatalogueField { ProjectCode, Client, ClientName, TicketPrefix, RemoveClient, Form }

internal class CatalogueError(val message: String, val field: CatalogueField)

internal fun Project.problem(projects: List<Project>): CatalogueError? {
    val current = projects.find { it.id == id }
    if (current?.client != null && current.client.id != client?.id)
        return CatalogueError("A project's client is permanent", CatalogueField.Client)
    if (current != null && current.code != code)
        return CatalogueError("Project code is permanent", CatalogueField.ProjectCode)
    val cleaned = code.displayName().uppercase(Locale.ROOT)
    if (cleaned.isEmpty()) return CatalogueError("Enter a project code", CatalogueField.ProjectCode)
    if (cleaned.length > 100)
        return CatalogueError("Use at most 100 characters for the project code", CatalogueField.ProjectCode)
    if (projects.any { it.id != id && it.code.nameKey() == cleaned.nameKey() })
        return CatalogueError("That project code is already in use", CatalogueField.ProjectCode)
    return null
}

internal fun List<Project>.matching(query: String): List<Project> {
    val key = query.nameKey()
    val codeKey = query.uppercase(Locale.ROOT).nameKey()
    return filter { project ->
        codeKey in project.code.nameKey() || key in project.description.orEmpty().nameKey()
    }
}

internal interface ProjectStore {
    suspend fun saveProject(before: Project?, next: Project)
}
