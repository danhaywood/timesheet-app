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
    copy(name = name.displayName().uppercase(Locale.ROOT), aliases = aliases.map { it.displayName() })

internal enum class CatalogueField { ProjectName, Client, Alias, ClientName, RemoveClient, Form }

internal class CatalogueError(val message: String, val field: CatalogueField, val index: Int? = null)

internal fun Project.problem(projects: List<Project>): CatalogueError? {
    val current = projects.find { it.id == id }
    if (current?.client != null && current.client.id != client?.id)
        return CatalogueError("A project's client is permanent", CatalogueField.Client)
    val code = name.displayName().uppercase(Locale.ROOT)
    if (code.length > 100)
        return CatalogueError("Use at most 100 characters for the project code", CatalogueField.ProjectName)
    val key = code.nameKey()
    if (key.isEmpty())
        return CatalogueError("Enter a project name", CatalogueField.ProjectName)
    if (projects.any { it.id != id && it.name.uppercase(Locale.ROOT).nameKey() == key })
        return CatalogueError("That project name is already in use", CatalogueField.ProjectName)
    if (current?.aliases == aliases && (current.name == code || aliases.none { it.nameKey() == key })) return null
    if (aliases.joinToString(", ") { it.displayName() }.length > 1000)
        return CatalogueError("Use at most 1000 characters for aliases including separators", CatalogueField.Alias, aliases.lastIndex)
    val seen = mutableSetOf(key)
    for ((index, alias) in aliases.withIndex()) {
        if (',' in alias)
            return CatalogueError("Enter each alias separately without commas", CatalogueField.Alias, index)
        if (alias.displayName().length > 100)
            return CatalogueError("Use at most 100 characters per alias", CatalogueField.Alias, index)
        val value = alias.nameKey()
        if (value.isEmpty())
            return CatalogueError("Enter an alias or remove the empty field", CatalogueField.Alias, index)
        if (!seen.add(value))
            return CatalogueError("Use different names and aliases within this project", CatalogueField.Alias, index)
    }
    return null
}

internal fun List<Project>.matching(query: String): List<Project> {
    val key = query.nameKey()
    val codeKey = query.uppercase(Locale.ROOT).nameKey()
    return filter { project ->
        codeKey in project.name.uppercase(Locale.ROOT).nameKey() || project.aliases.any { key in it.nameKey() }
    }
}

internal interface ProjectStore {
    suspend fun saveProject(before: Project?, next: Project)
}
