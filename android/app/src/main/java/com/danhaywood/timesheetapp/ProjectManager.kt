package com.danhaywood.timesheetapp

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.util.UUID

/** Retained alongside the working day so recreation keeps drafts and in-flight writes. */
internal class ProjectManager {
    var query by mutableStateOf("")
    var original: Project? = null
        private set
    var draft by mutableStateOf<Project?>(null)
        private set
    var saving by mutableStateOf(false)
    var error by mutableStateOf<String?>(null)

    fun edit(project: Project?) {
        if (saving) return
        original = project
        change(project ?: Project(UUID.randomUUID(), "", Project.Alpha.argb))
    }

    fun change(project: Project?) {
        if (saving) return
        draft = project
        error = null
    }
}
