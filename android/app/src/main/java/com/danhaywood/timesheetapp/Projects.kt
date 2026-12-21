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

internal fun Project.problem(projects: List<Project>): String? {
    val current = projects.find { it.id == id }
    if (current?.client != null && current.client.id != client?.id) return "A project's client is permanent"
    val code = name.displayName().uppercase(Locale.ROOT)
    if (code.length > 100) return "Use at most 100 characters for the project code"
    val key = code.nameKey()
    if (key.isEmpty()) return "Enter a project name"
    if (projects.any { it.id != id && it.name.uppercase(Locale.ROOT).nameKey() == key }) return "That project name is already in use"
    if (current?.aliases == aliases && (current.name == code || aliases.none { it.nameKey() == key })) return null
    if (aliases.joinToString(", ") { it.displayName() }.length > 1000) return "Use at most 1000 characters for aliases including separators"
    val seen = mutableSetOf(key)
    for (alias in aliases) {
        if (',' in alias) return "Enter each alias separately without commas"
        if (alias.displayName().length > 100) return "Use at most 100 characters per alias"
        val value = alias.nameKey()
        if (value.isEmpty()) return "Enter an alias or remove the empty field"
        if (!seen.add(value)) return "Use different names and aliases within this project"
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
