package com.danhaywood.timesheetapp

private val originalStarters = linkedMapOf(
    "DSP" to listOf("TDA1", "TDA2"),
    "ECP" to listOf("BA-CM (maint)", "BA-CM (admin)", "BA-CP-EINVFR", "BA-CP-GRANim",
        "BA-CS (incidents)", "BA-M-ESTUIX", "DP-CM-PFMAIN", "DP-CP-UPGDT"),
    "HAL" to listOf("HAL admin", "Causeway"),
    "Home" to listOf("Domestic")
)

internal val starterProjects = originalStarters.mapValues { (_, names) -> names.map { it.upgradedProjectCode() } }
