package com.danhaywood.timesheetapp

import java.time.LocalTime
import java.util.UUID

internal data class Project(
    val id: UUID,
    val name: String,
    val argb: Int,
    val active: Boolean = true,
    val aliases: List<String> = emptyList(),
    val client: Client? = null,
    val description: String? = null
) {
    companion object {
        val Alpha = Project(UUID.fromString("cbffbf42-0299-412c-8f9c-8f0455999229"), "Alpha", 0xFF4772E8.toInt())
        val Beta = Project(UUID.fromString("37ee8322-5eb2-4021-a6e6-06afd4245e59"), "Beta", 0xFF009579.toInt())
        val Gamma = Project(UUID.fromString("7f815c42-b6b0-4a69-9c17-0d5c12506c45"), "Gamma", 0xFFE18A19.toInt())
        val Delta = Project(UUID.fromString("26e74f7b-0683-4c5d-8a89-59f927d137f9"), "Delta", 0xFF9153D6.toInt())
        val Admin = Project(UUID.fromString("0a5437f8-fb26-4480-9038-752c1a03ebc4"), "Admin", 0xFFDA526C.toInt())
        val Domestic = Project(UUID.fromString("95a7d3db-94e1-4c70-9883-4817b947127f"), "Domestic", 0xFF64778C.toInt())
        val entries = listOf(Alpha, Beta, Gamma, Delta, Admin, Domestic)
    }
}

internal data class Allocation(
    val project: Project,
    val start: Int,
    val end: Int,
    val description: String = "",
    val id: UUID = UUID.randomUUID(),
    val links: Set<TicketLink> = emptySet(),
    val nullNotes: Boolean = false
) {
    val ready: Boolean?
        get() = exportReady(project.client?.ticketPolicy, (end - start) * 60L, links.map { it.allocatedSeconds })

    val timeRange get() = "${time(start)}–${time(end)}"
}

// Invalid drag previews can cross midnight before the user releases them.
internal fun time(minutes: Int): String {
    val clock = LocalTime.MIDNIGHT.plusMinutes(minutes.toLong())
    return when {
        minutes < 0 -> "$clock (−1d)"
        minutes == 24 * 60 -> "24:00"
        minutes > 24 * 60 -> "$clock (+1d)"
        else -> clock.toString()
    }
}

internal object GridHours {
    const val start = 5 * 60
    const val coreStart = 6 * 60
    const val coreEnd = 19 * 60
    const val end = 24 * 60
    const val interval = 15
}

internal fun exportReady(policy: String?, duration: Long, amounts: List<Long?>): Boolean? {
    if (policy == "OPTIONAL") return true
    if (policy != "ITEMISED") return null
    var remaining = duration
    for (amount in amounts) {
        if (amount == null || amount <= 0 || amount > remaining) return false
        remaining -= amount
    }
    return remaining == 0L
}
