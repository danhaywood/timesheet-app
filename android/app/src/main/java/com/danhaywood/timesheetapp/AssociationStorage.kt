package com.danhaywood.timesheetapp

import androidx.room.*
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import timesheet.shared.CatalogueDecision
import timesheet.shared.CatalogueIdentity

// One working installation per database. Disconnect only removes ConnectionFile.
@Entity(tableName = "catalogue_identity")
internal data class Association(
    @PrimaryKey val id: Int = 1, val origin: String, val owner: String, val dataset: String, val restore: String
) {
    fun identity() = CatalogueIdentity(origin, owner, dataset, restore)
}

@Entity(tableName = "catalogue_evidence")
internal data class Evidence(@PrimaryKey val record: String, val generation: String?, val reason: String?)

@Entity(tableName = "catalogue_deletions")
internal data class Deletion(@PrimaryKey val ordinal: Int, @Embedded val removed: RemovedGeneration)

internal val associationMigration = object : Migration(15, 16) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("""CREATE TABLE catalogue_identity (id INTEGER NOT NULL PRIMARY KEY,
            origin TEXT NOT NULL, owner TEXT NOT NULL, dataset TEXT NOT NULL, restore TEXT NOT NULL)""")
        db.execSQL("""CREATE TABLE catalogue_evidence (record TEXT NOT NULL PRIMARY KEY,
            generation TEXT, reason TEXT)""")
        db.execSQL("""CREATE TABLE catalogue_deletions (ordinal INTEGER NOT NULL PRIMARY KEY,
            record TEXT NOT NULL, generation TEXT NOT NULL, client TEXT)""")
    }
}

@Dao
internal interface AssociationDao {
    @Query("SELECT * FROM catalogue_identity WHERE id=1") suspend fun read(): Association?
    @Query("SELECT * FROM catalogue_evidence ORDER BY record") suspend fun evidence(): List<Evidence>
    @Query("SELECT * FROM catalogue_deletions ORDER BY ordinal") suspend fun history(): List<Deletion>
    @Insert suspend fun insert(identity: Association)
    @Upsert suspend fun save(rows: List<Evidence>)
    @Insert suspend fun append(rows: List<Deletion>)
}

internal data class AssociationReview(
    val download: CatalogueDownload, val plan: AssociationPlan,
    val baseline: List<AgreedRecord>, val working: Map<String, String>,
    val queued: List<PendingRow>, val reserved: Set<String>
)

internal suspend fun TimesheetDatabase.compare(download: CatalogueDownload): AssociationReview {
    val owner = download.identity.ownerId
    require(installation().read() == Installation(state = SetupState.Installed, owner = owner))
    require(identities().ownerIds() == listOf(owner) && identities().owners().single() == download.owner)
    val baseline = installation().baseline()
    val refs = identities().references(owner).filter { it.record.catalogueKey() }.associateBy { it.record }
    val agreed = baseline.associate {
        require(it.owner == owner && it.format == 1)
        require(refs[it.record] == ServerReference(owner, it.record, it.record.substringAfter('/'), it.revision))
        it.record to CatalogueVersion(it.revision, fields(it.payload))
    }
    require(agreed.keys == refs.keys)
    val local = SetupCatalogue(AndroidWeek(download.owner, projects().clients(), projects().projects(),
        projects().aliases(), tickets().all(), emptyList(), emptyList())).agreedValues()
    val queued = pending().all()
    val reserved = projects().reservedCodes().toSet()
    val protected = queued.flatMap { it.edit().targets }.toMutableSet()
    reserved.mapTo(protected) { "client/$it" }
    for (key in agreed.keys + local.keys) {
        if (agreed[key]?.fields != local[key]?.let(::fields)) protected += key
    }
    val snapshot = download.snapshot
    val values = snapshot.agreedValues()
    val incoming = snapshot.references.associate {
        it.record to CatalogueVersion(it.revision, fields(values.getValue(it.record)))
    }
    val saved = association().read()?.identity()
    val evidence = association().evidence()
    val deleted = association().history()
    val plan = compareCatalogue(download.identity, Binding(download.identity.origin, owner), saved,
        agreed, incoming, protected, evidence.mapNotNull { row -> row.generation?.let { row.record to it } }.toMap(),
        download.generations, download.deletions,
        evidence.mapNotNull { row -> row.reason?.let { row.record to it } }.toMap(), deleted.map { it.removed })
    return AssociationReview(download, plan, baseline, local, queued, reserved)
}

internal suspend fun AssociationDao.record(download: CatalogueDownload, matches: Map<String, String>,
    exceptions: Map<String, String>) {
    val old = evidence().associateBy { it.record }
    val rows = (matches.keys + exceptions.keys).map { key ->
        Evidence(key, matches[key] ?: old[key]?.generation, exceptions[key])
    }.filter { old[it.record] != it }
    if (rows.isNotEmpty()) save(rows)
    val count = history().size
    if (count < download.deletions.size)
        append(download.deletions.mapIndexed(::Deletion).drop(count))
}

private suspend fun AssociationDao.establish(download: CatalogueDownload, plan: AssociationPlan? = null) {
    val id = download.identity
    insert(Association(1, id.origin, id.ownerId, id.datasetId, id.restoreId))
    record(download, plan?.matches ?: download.generations, plan?.exceptions.orEmpty())
}

internal suspend fun TimesheetDatabase.installAssociated(download: CatalogueDownload) = withTransaction {
    if (installation().read().state == SetupState.Installed) {
        require(association().read()?.identity() == download.identity)
        return@withTransaction
    }
    require(association().read() == null && association().evidence().isEmpty() && association().history().isEmpty())
    install(download.snapshot)
    association().establish(download)
}

internal suspend fun TimesheetDatabase.confirmAssociation(review: AssociationReview) = withTransaction {
    require(review.plan.decision == CatalogueDecision.CONFIRM_FIRST_ASSOCIATION)
    require(compare(review.download) == review)
    association().establish(review.download, review.plan)
}

internal sealed interface CatalogueResult {
    data class Review(val review: AssociationReview) : CatalogueResult
    data class Applied(val plan: CataloguePlan) : CatalogueResult
    data class Blocked(val decision: CatalogueDecision) : CatalogueResult
}

internal suspend fun TimesheetDatabase.receive(download: CatalogueDownload): CatalogueResult = withTransaction {
    val review = compare(download)
    val plan = review.plan
    when (plan.decision) {
        CatalogueDecision.CONFIRM_FIRST_ASSOCIATION -> CatalogueResult.Review(review)
        CatalogueDecision.READY -> {
            val changes = refreshCatalogue(download.snapshot, plan.exceptions)
            association().record(download, download.generations.filterKeys { changes.accepts(it) }, plan.exceptions)
            CatalogueResult.Applied(changes)
        }
        else -> CatalogueResult.Blocked(plan.decision)
    }
}
