package trial.consumer

import trial.TypedWeekQuery

fun allocations(day: TypedWeekQuery.Day): List<Int?> =
    requireNotNull(day.activities).requireNoNulls().flatMap { activity ->
        requireNotNull(activity.links).requireNoNulls().map { it.allocatedSeconds }
    }
