package com.danhaywood.timesheetapp


// Keep the Causeway starter labels independent of the shorter Android codes.
internal fun String.upgradedProjectCode(): String = when (val code = displayName().uppercase()) {
    "BA-CM (MAINT)" -> "BA-CM (MNT)"
    "BA-CM (ADMIN)" -> "BA_CM (ADM)"
    else -> code
}
