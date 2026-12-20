package com.danhaywood.timesheetapp

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.time.YearMonth

/** Keep the exact period through recreation, even if the local month rolls over. */
internal class MonthlyReport(val store: MonthlyStore, private val current: () -> YearMonth) {
    var month by mutableStateOf(current().minusMonths(1))
        private set
    var byClient by mutableStateOf(true)

    fun previousMonth() {
        month = current().minusMonths(1)
    }

    fun currentMonth() {
        month = current()
    }
}
