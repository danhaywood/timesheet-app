package com.danhaywood.timesheetapp

import java.util.Locale

internal fun String.displayName() = buildString {
    for (char in this@displayName.trim()) {
        if (!char.isWhitespace()) append(char)
        else if (lastOrNull() != ' ') append(' ')
    }
}

internal fun String.nameKey() = displayName().lowercase(Locale.ROOT)

internal fun List<Project>.clientNames() = mapNotNull { it.client }
    .distinctBy { it.nameKey() }.sortedBy { it.nameKey() }

internal fun Project.normalised(projects: List<Project> = emptyList()): Project {
    val label = client?.displayName()?.takeIf { it.isNotEmpty() }
    val existing = label?.let { name ->
        projects.firstOrNull { it.client?.nameKey() == name.nameKey() }?.client
    }
    return copy(name = name.displayName(), aliases = aliases.map { it.displayName() }, client = existing ?: label)
}

internal fun Project.problem(projects: List<Project>): String? {
    val key = name.nameKey()
    if (key.isEmpty()) return "Enter a project name"
    if (projects.any { it.id != id && it.name.nameKey() == key }) return "That project name is already in use"
    val seen = mutableSetOf(key)
    for (alias in aliases) {
        val value = alias.nameKey()
        if (value.isEmpty()) return "Enter an alias or remove the empty field"
        if (!seen.add(value)) return "Use different names and aliases within this project"
    }
    return null
}

internal fun List<Project>.matching(query: String): List<Project> {
    val key = query.nameKey()
    return filter { project ->
        key in project.name.nameKey() || project.aliases.any { key in it.nameKey() }
    }
}

internal interface ProjectStore {
    suspend fun saveProject(before: Project?, next: Project)
}
