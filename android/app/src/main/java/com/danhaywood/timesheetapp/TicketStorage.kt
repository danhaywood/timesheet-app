package com.danhaywood.timesheetapp

import androidx.room.*
import java.util.UUID

@Entity(tableName = "tickets",
    foreignKeys = [ForeignKey(ClientRow::class, ["id"], ["clientId"])],
    indices = [Index("clientId"), Index("number", unique = true)])
internal data class TicketRow(
    @PrimaryKey val id: String,
    val clientId: String,
    val number: String,
    val numberKey: String,
    val title: String,
    val description: String,
    @ColumnInfo(defaultValue = "0") val nullTitle: Boolean = false,
    @ColumnInfo(defaultValue = "0") val nullDescription: Boolean = false
) {
    fun ticket() = Ticket(UUID.fromString(clientId), number, title, description, UUID.fromString(id), nullTitle, nullDescription)
}

@Dao
internal interface TicketDao {
    @Query("SELECT * FROM tickets")
    suspend fun all(): List<TicketRow>

    @Query("SELECT * FROM allocations WHERE date != :date AND ticketNumbers != ''")
    suspend fun otherUses(date: String): List<AllocationRow>

    @Query("SELECT * FROM tickets WHERE id = :id")
    suspend fun find(id: String): TicketRow?

    @Query("DELETE FROM tickets WHERE id = :id AND clientId = :client AND NOT EXISTS (SELECT 1 FROM allocations WHERE instr(',' || ticketNumbers || ',', ',' || tickets.number || ',') > 0)")
    suspend fun deleteUnused(id: String, client: String): Int

    @Insert suspend fun insert(ticket: TicketRow)
    @Update suspend fun update(ticket: TicketRow)
}

internal fun AllocationRow.usageStamp() = usageStamp(date, start.takeIf { unscheduledSeconds == null })

internal suspend fun TicketDao.book(date: String): TicketBook {
    val tickets = all().map { it.ticket() }
    val byNumber = tickets.associateBy { it.number }
    val last = mutableMapOf<UUID, String>()
    for (entry in otherUses(date)) for (number in entry.ticketNumbers.readNumbers()) {
        last.merge(byNumber.getValue(number).id, entry.usageStamp(), ::maxOf)
    }
    return TicketBook(tickets.associateBy { it.id }, last)
}

internal suspend fun TicketDao.writeTickets(before: TicketBook, changes: Collection<Ticket>) {
    for (ticket in changes) {
        val row = TicketRow(ticket.id.toString(), ticket.clientId.toString(), ticket.number, ticket.key,
            ticket.title, ticket.description, ticket.nullTitle, ticket.nullDescription)
        if (ticket.id in before.tickets) update(row) else insert(row)
    }
}
