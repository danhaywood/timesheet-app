package com.danhaywood.timesheetapp

import java.util.UUID

internal data class Client(
    val id: UUID = UUID.randomUUID(),
    val name: String = "",
    val included: Boolean = true,
    val ticketPrefix: String? = defaultTicketPrefix(name),
    val ticketPolicy: String? = null,
    val code: String = name.displayName().uppercase()
) {
    fun normalised() = copy(code = code.ifBlank { name }.displayName().uppercase(), name = name.displayName(), ticketPrefix = ticketPrefix?.ticketNumber()?.ifEmpty { null })

    fun enteredNumber(input: String): String {
        val code = input.ticketNumber()
        return if (ticketPrefix != null && code.isNotEmpty() && code.all { it in '0'..'9' } && !code.startsWith(ticketPrefix))
            ticketPrefix + code else code
    }

    val prefixTooLong get() = ticketPrefix.orEmpty().ticketNumber().length > 254

    fun problem(clients: List<Client>): String? {
        val key = name.nameKey()
        return when {
            key.isEmpty() -> "Enter a client name"
            ',' in ticketPrefix.orEmpty() -> "Ticket prefixes cannot contain commas"
            code.length !in 1..100 || code != code.displayName().uppercase() -> "Enter a valid client code"
            clients.any { it.id == id && it.code != code } -> "Client code is permanent"
            prefixTooLong -> "Use at most 254 characters for the ticket prefix"
            name.displayName().length > 100 && clients.none { it.id == id && it.name == name } ->
                "Use at most 100 characters for the client name"
            clients.any { it.id != id && it.name.nameKey() == key } -> "That client name is already in use"
            clients.any { it.id != id && it.code == code } -> "Client code already in use"
            else -> null
        }
    }
}

internal fun defaultTicketPrefix(name: String) = if (name.nameKey() == "dsp") "WI#" else null

internal interface ClientStore {
    suspend fun saveClient(before: Client?, next: Client)
    suspend fun removeClient(client: Client)
}
