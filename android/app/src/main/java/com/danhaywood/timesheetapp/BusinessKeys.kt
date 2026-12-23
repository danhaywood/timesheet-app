package com.danhaywood.timesheetapp

internal fun String.businessCode(): String = displayName().uppercase().also {
    require(it.length in 1..100) { "Use a code of 1 to 100 characters" }
}

internal fun String.ticketKey(): String = ticketNumber().also {
    require(it.length in 1..255 && ',' !in it) { "Use a ticket number of 1 to 255 characters without commas" }
}

internal fun Iterable<String>.storedNumbers(): String {
    val seen = linkedSetOf<String>()
    for (input in this) {
        val key = input.ticketKey()
        require(seen.add(key)) { "Duplicate ticket $key" }
    }
    return seen.joinToString(",")
}

internal fun String.readNumbers(): List<String> =
    if (isEmpty()) emptyList() else split(',').also { require(it.storedNumbers() == this) }
