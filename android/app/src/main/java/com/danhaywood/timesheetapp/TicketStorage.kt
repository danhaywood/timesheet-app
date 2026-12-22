package com.danhaywood.timesheetapp

import androidx.room.*
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import java.util.UUID

@Entity(tableName = "tickets",
    foreignKeys = [ForeignKey(ClientRow::class, ["id"], ["clientId"])],
    indices = [Index("clientId", "numberKey", unique = true)])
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

@Entity(tableName = "activity_tickets",
    foreignKeys = [
        ForeignKey(AllocationRow::class, ["id"], ["allocationId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(TicketRow::class, ["id"], ["ticketId"])
    ], indices = [Index("allocationId", "ticketId", unique = true), Index("ticketId")])
internal data class LinkRow(@PrimaryKey val id: String, val allocationId: String, val ticketId: String,
    val allocatedSeconds: Long? = null) {
    fun link() = TicketLink(UUID.fromString(ticketId), UUID.fromString(id), allocatedSeconds)
}

internal val ticketMigration = object : Migration(5, 6) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("""CREATE TABLE tickets (
            id TEXT NOT NULL PRIMARY KEY, clientId TEXT NOT NULL REFERENCES clients(id),
            number TEXT NOT NULL, numberKey TEXT NOT NULL, title TEXT NOT NULL, description TEXT NOT NULL)""")
        db.execSQL("CREATE UNIQUE INDEX index_tickets_clientId_numberKey ON tickets(clientId, numberKey)")
        db.execSQL("""CREATE TABLE activity_tickets (
            id TEXT NOT NULL PRIMARY KEY, allocationId TEXT NOT NULL REFERENCES allocations(id) ON DELETE CASCADE,
            ticketId TEXT NOT NULL REFERENCES tickets(id))""")
        db.execSQL("CREATE UNIQUE INDEX index_activity_tickets_allocationId_ticketId ON activity_tickets(allocationId, ticketId)")
        db.execSQL("CREATE INDEX index_activity_tickets_ticketId ON activity_tickets(ticketId)")
    }
}

internal data class TicketUse(val ticketId: String, val stamp: String)

@Dao
internal interface TicketDao {
    @Query("SELECT * FROM tickets")
    suspend fun all(): List<TicketRow>

    @Query("""SELECT l.* FROM activity_tickets l JOIN allocations a ON a.id = l.allocationId
        WHERE a.date = :date ORDER BY l.rowid""")
    suspend fun links(date: String): List<LinkRow>

    @Query("""SELECT l.ticketId, MAX(a.date || printf('%04d', a.start)) AS stamp
        FROM activity_tickets l JOIN allocations a ON a.id = l.allocationId
        WHERE a.date != :date GROUP BY l.ticketId""")
    suspend fun otherUses(date: String): List<TicketUse>

    @Query("SELECT * FROM tickets WHERE id = :id")
    suspend fun find(id: String): TicketRow?

    @Query("DELETE FROM tickets WHERE id = :id AND clientId = :client AND NOT EXISTS (SELECT 1 FROM activity_tickets WHERE ticketId = :id)")
    suspend fun deleteUnused(id: String, client: String): Int

    @Insert suspend fun insert(ticket: TicketRow)
    @Update suspend fun update(ticket: TicketRow)
    @Insert suspend fun link(row: LinkRow)
    @Query("DELETE FROM activity_tickets WHERE id = :id")
    suspend fun unlink(id: String)
}

internal suspend fun TicketDao.book(date: String) = TicketBook(
    all().map { it.ticket() }.associateBy { it.id },
    otherUses(date).associate { UUID.fromString(it.ticketId) to it.stamp },
)

internal suspend fun TicketDao.writeTickets(before: TicketBook, changes: Collection<Ticket>) {
    for (ticket in changes) {
        val row = TicketRow(ticket.id.toString(), ticket.clientId.toString(), ticket.number, ticket.key,
            ticket.title, ticket.description, ticket.nullTitle, ticket.nullDescription)
        if (ticket.id in before.tickets) update(row) else insert(row)
    }
}

internal suspend fun TicketDao.writeLinks(old: Allocation?, entry: Allocation) {
    val previous = old?.links.orEmpty()
    for (removed in previous - entry.links) unlink(removed.id.toString())
    for (added in entry.links - previous) {
        link(LinkRow(added.id.toString(), entry.id.toString(), added.ticketId.toString(), added.allocatedSeconds))
    }
}
