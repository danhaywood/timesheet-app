package com.danhaywood.timesheetapp

import android.content.Context
import androidx.room.*
import java.time.LocalDate
import java.time.YearMonth
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Entity(
    tableName = "allocations",
    foreignKeys = [ForeignKey(ProjectRow::class, ["id"], ["projectId"])],
    indices = [Index("date", "start"), Index("projectId")]
)
internal data class AllocationRow(
    @PrimaryKey val id: String,
    val projectId: String,
    val date: String,
    val start: Int,
    val end: Int,
    val description: String,
    // Timed endpoints are exact minutes. Unscheduled work has no endpoints.
    val unscheduledSeconds: Long? = null,
    @ColumnInfo(defaultValue = "0") val nullNotes: Boolean = false,
    val ticketNumbers: String = "",
    @ColumnInfo(defaultValue = "'ANDROID'") val origin: ActivityOrigin = ActivityOrigin.ANDROID
)

@Dao
internal interface TimesheetDao {
    @Query("SELECT * FROM allocations WHERE date = :date ORDER BY start, id")
    suspend fun entries(date: String): List<AllocationRow>

    @Query("""
        SELECT p.id, p.code AS name, c.name AS client, p.clientId, c.included, p.active, p.argb, SUM(COALESCE(a.unscheduledSeconds / 60, a.`end` - a.start)) AS minutes
        FROM allocations a JOIN projects p ON p.id = a.projectId
        LEFT JOIN clients c ON c.id = p.clientId
        WHERE a.date >= :first AND a.date < :until
        GROUP BY p.code ORDER BY p.position
    """)
    fun totals(first: String, until: String): Flow<List<ProjectMinutes>>

    @Insert suspend fun insert(row: AllocationRow)
    @Update suspend fun update(row: AllocationRow)
    @Query("DELETE FROM allocations WHERE date = :date AND id = :id")
    suspend fun delete(date: String, id: String)
}

@Database(entities = [ProjectRow::class, AliasRow::class, AllocationRow::class, ClientRow::class,
    TicketRow::class, RetiredClient::class, PendingRow::class, ServerReference::class, WeekOwner::class,
    Installation::class, AgreedRecord::class, Association::class, Evidence::class, Deletion::class,
    Attempt::class, Resolution::class, Correction::class, FeedState::class, DownloadedDay::class, BookingBase::class, BookingAttempt::class, SyncState::class],
    version = 19, exportSchema = true)
internal abstract class TimesheetDatabase : RoomDatabase() {
    abstract fun activities(): ActivityDao
    abstract fun status(): SyncStateDao
    abstract fun sync(): SyncDao
    abstract fun association(): AssociationDao
    abstract fun installation(): InstallationDao
    abstract fun identities(): IdentityDao
    abstract fun pending(): PendingDao
    abstract fun tickets(): TicketDao
    abstract fun projects(): ProjectDao
    abstract fun timesheet(): TimesheetDao

    companion object {
        private val projectCodeMigration = object : androidx.room.migration.Migration(12, 13) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("DROP INDEX index_projects_nameKey")
            }
        }

        // Before replication only Android could create local allocations.
        private val recordingMigration = object : androidx.room.migration.Migration(13, 14) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.query("SELECT 1 FROM allocations WHERE unscheduledSeconds IS NOT NULL LIMIT 1").use {
                    check(!it.moveToFirst()) { "Existing unplaced work requires explicit migration" }
                }
                db.execSQL("ALTER TABLE allocations ADD COLUMN origin TEXT NOT NULL DEFAULT 'ANDROID'")
                db.execSQL("ALTER TABLE week_owners ADD COLUMN recordsTimes INTEGER NOT NULL DEFAULT 1")
            }
        }

        fun builder(context: Context, name: String) =
            Room.databaseBuilder(context.applicationContext, TimesheetDatabase::class.java, name)
                .addMigrations(projectCodeMigration, recordingMigration, setupMigration, associationMigration, journalMigration, activityMigration, syncStateMigration)
                .addCallback(newInstallation)

        fun open(context: Context, name: String) = builder(context, name).build()
    }
}

// Kept outside the editable list so a replacement day cannot delete unseen work.
internal data class DayContext(
    val hidden: List<AllocationRow> = emptyList(),
    val references: Map<String, ServerReference> = emptyMap()
) {
    val firstFree = hidden.maxOfOrNull { it.end }?.coerceAtLeast(GridHours.start) ?: GridHours.start
}

internal data class DaySnapshot(
    val date: LocalDate,
    val projects: List<Project>,
    val entries: List<Allocation>,
    val clients: List<Client> = emptyList(),
    val book: TicketBook = TicketBook(),
    val context: DayContext = DayContext()
) {
    // Other days can change recent suggestions without invalidating this edit.
    fun sameRecords(other: DaySnapshot) =
        book.tickets == other.book.tickets && copy(book = other.book) == other

    fun confirms(before: DaySnapshot, next: List<Allocation>, changes: List<Ticket>) =
        date == before.date && context == before.context && entries == next && changes.all { book.tickets[it.id] == it.copy(number = it.number.ticketNumber()) }
}

internal interface DayStore {
    val pendingCount: Flow<Int>? get() = null
    fun observe(date: LocalDate): Flow<DaySnapshot>
    suspend fun save(before: DaySnapshot, next: List<Allocation>)
    suspend fun saveWithTickets(before: DaySnapshot, next: List<Allocation>, changes: List<Ticket>) {
        require(changes.isEmpty())
        save(before, next)
    }
    suspend fun restore(before: DaySnapshot, previous: List<Allocation>) = save(before, previous)
}

internal class RoomDayStore(private val db: TimesheetDatabase) : DayStore, ProjectStore, MonthlyStore, ClientStore, TicketStore {
    override val pendingCount = db.pending().count()

    suspend fun installedOwner() = db.identities().owners().single().also {
        require(db.installation().read() == Installation(state = SetupState.Installed, owner = it.id))
    }
    val corrections = db.sync().history()
    fun catalogueSync(transport: MobileTransport, guard: suspend () -> Unit) = CatalogueSync(db, transport, guard)
    suspend fun associate(review: AssociationReview) = db.confirmAssociation(review)

    override suspend fun changeTicket(client: Client, ticket: Ticket, remove: Boolean, protectedIds: Set<UUID>) {
        db.withTransaction {
            val owner = ticket.clientId.toString()
            require(client.id == ticket.clientId)
            check(db.projects().clients().single { it.id == owner }.client() == client)
            val tickets = db.tickets()
            val id = ticket.id.toString()
            val current = tickets.find(id)?.ticket()
            if (remove) {
                require(ticket.id !in protectedIds)
                if (current != null) {
                    check(current == ticket && tickets.deleteUnused(id, owner) == 1)
                }
            } else {
                val canonical = ticket.canonical()
                if (current == null) tickets.writeTickets(TicketBook(), listOf(canonical))
                else check(current == canonical)
            }
            db.record(PendingEdit(current?.snapshot().orEmpty(),
                if (remove) emptyMap() else ticket.canonical().snapshot()))
        }
    }

    override suspend fun saveClient(before: Client?, next: Client) {
        db.withTransaction { db.projects().writeClient(before, next)?.let { db.record(it) } }
    }

    override suspend fun removeClient(client: Client) {
        db.withTransaction {
            val dao = db.projects()
            val current = dao.clients().find { it.id == client.id.toString() } ?: return@withTransaction
            check(current.client() == client && dao.deleteUnused(current.id) == 1)
            dao.reserve(RetiredClient(current.code))
            db.record(PendingEdit(client.snapshot(), emptyMap()))
        }
    }

    private val dao = db.timesheet()

    override suspend fun saveProject(before: Project?, next: Project) {
        db.withTransaction { db.projects().write(before, next)?.let { db.record(it) } }
    }

    override fun totals(month: YearMonth) =
        dao.totals(month.atDay(1).toString(), month.plusMonths(1).atDay(1).toString())

    override fun observe(date: LocalDate) =
        db.invalidationTracker.createFlow("clients", "projects", "project_aliases", "allocations",
            "tickets", "server_references", "week_owners").map {
            db.withTransaction { read(date) }
        }

    private suspend fun read(date: LocalDate): DaySnapshot {
        val clients = db.projects().clients().map { it.client() }
        val projects = db.projects().run { catalogue(projects(), clients) }
        val byId = projects.associateBy { it.id.toString() }
        val book = db.tickets().book(date.toString())
        val byNumber = book.tickets.values.associateBy { it.number }
        val (hidden, visible) = dao.entries(date.toString()).partition {
            it.unscheduledSeconds != null || it.start < GridHours.start
        }
        val context = DayContext(hidden, db.identities().base())
        val entries = visible.map {
            Allocation(byId.getValue(it.projectId), it.start, it.end, it.description, UUID.fromString(it.id),
                it.ticketNumbers.readNumbers().map { number -> TicketLink(byNumber.getValue(number).id) }.toSet(), it.nullNotes, it.origin)
        }
        check(validationProblem(entries) == null && entries.all(book::accepts))
        return DaySnapshot(date, projects, entries, clients, book, context)
    }

    override suspend fun save(before: DaySnapshot, next: List<Allocation>) =
        writeDay(before, next, restoring = false)

    override suspend fun saveWithTickets(before: DaySnapshot, next: List<Allocation>, changes: List<Ticket>) =
        writeDay(before, next, restoring = false, changes = changes)

    // Only Undo and Redo supply a retained, previously committed snapshot.
    override suspend fun restore(before: DaySnapshot, previous: List<Allocation>) =
        writeDay(before, previous, restoring = true)

    private suspend fun writeDay(before: DaySnapshot, next: List<Allocation>, restoring: Boolean,
        changes: List<Ticket> = emptyList()) {
        db.withTransaction {
            val current = read(before.date)
            val book = before.book.updated(changes)
            require(changes.all { ticket -> next.any { entry -> entry.links.any { it.ticketId == ticket.id } } })
            require(next.all(book::accepts))
            // A retry can follow a successful transaction whose acknowledgement was lost.
            if (current.confirms(before, next, changes)) return@withTransaction
            check(current.sameRecords(before)) { "Day has changed" }
            require(next.none { entry -> current.context.hidden.any { it.id == entry.id.toString() } })
            if (!restoring) require(clashProblem(current.entries, next, current.context) == null)
            require(validationProblem(next) == null && next.all { it.project in current.projects })
            val date = before.date.toString()
            val original = current.entries.associateBy { it.id }
            require(restoring || next.all { it.project.active || original[it.id]?.project?.id == it.project.id })
            db.tickets().writeTickets(before.book, changes.map { book.tickets.getValue(it.id) })
            val retained = next.map { it.id }.toSet()
            for (id in original.keys - retained) dao.delete(date, id.toString())
            for (entry in next) {
                val old = original[entry.id]
                if (old != null) require(old.origin == entry.origin)
                else if (!restoring) require(entry.origin == ActivityOrigin.ANDROID)
                if (old == entry) continue
                val row = AllocationRow(entry.id.toString(), entry.project.id.toString(), date,
                    entry.start, entry.end, entry.description, nullNotes = entry.nullNotes, origin = entry.origin,
                    ticketNumbers = entry.links.map { book.tickets.getValue(it.ticketId).number }.storedNumbers())
                if (old == null) dao.insert(row) else dao.update(row)
            }
            db.record(PendingEdit(
                dayRecords(date, current.entries, changes.mapNotNull { current.book.tickets[it.id] }, current.book.tickets),
                dayRecords(date, next, changes.map { book.tickets.getValue(it.id) }, book.tickets)
            ), restoring = restoring, references = current.context.references)
        }
    }
}
