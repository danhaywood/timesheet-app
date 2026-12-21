package com.danhaywood.timesheetapp

import java.util.UUID

internal data class Client(
    val id: UUID = UUID.randomUUID(),
    val name: String = "",
    val included: Boolean = true
) {
    fun problem(clients: List<Client>): String? {
        val key = name.nameKey()
        return when {
            key.isEmpty() -> "Enter a client name"
            name.displayName().length > 100 && clients.none { it.id == id && it.name == name } ->
                "Use at most 100 characters for the client name"
            clients.any { it.id != id && it.name.nameKey() == key } -> "That client name is already in use"
            else -> null
        }
    }
}

internal interface ClientStore {
    suspend fun saveClient(before: Client?, next: Client)
    suspend fun removeClient(client: Client)
}
