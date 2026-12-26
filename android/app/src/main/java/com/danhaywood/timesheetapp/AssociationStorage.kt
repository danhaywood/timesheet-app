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
    val queued: List<PendingRow>, val reserved: Set<String>, val recoveryBlocked: Boolean = false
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
    val review = AssociationReview(download, plan, baseline, local, queued, reserved)
    if (plan.decision != CatalogueDecision.REVIEW || saved == null) return review
    // Recovery can only certify rows that still agree. Never reinterpret a
    // missing, edited or uncertain record as a creation on a restored server.
    val held = plan.exceptions.toMutableMap()
    for ((key, previous) in agreed) {
        if (previous.fields != incoming[key]?.fields || key in protected)
            held[key] = "Check changes after recovery"
    }
    sync().uncertain().forEach { held[it.record] = "Uncertain delivery before recovery" }
    return review.copy(plan = plan.copy(matches = plan.matches - held.keys, exceptions = held))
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
    val download = review.download
    require(compare(download) == review)
    if (review.plan.decision == CatalogueDecision.CONFIRM_FIRST_ASSOCIATION) {
        association().establish(download, review.plan)
        return@withTransaction
    }
    require(review.plan.decision == CatalogueDecision.REVIEW)
    val saved = requireNotNull(association().read())
    val restored = download.identity.restoreId
    require(saved.restore != restored) { "A new restore identity is required before recovery" }
    // Keep evidence from the reviewed predecessor, never its cursor or permission.
    // The new snapshot must prove each agreed booking before it is reused.
    for (base in activities().bases(saved.identity().scopeKey())) {
        if (base.agreed != null) activities().save(base.copy(scope = download.identity.scopeKey(),
            revision = 0,issue = restoreCheck))
    }
    sync().update(saved.copy(restore = restored))
    sync().clearMarkers()
    // A null generation prevents the new history from authorising a held edit.
    association().save(review.plan.exceptions.map { (key,reason) -> Evidence(key,null,reason) })
    val payloads = download.snapshot.agreedValues()
    for (ref in download.snapshot.references) if (ref.record in review.plan.matches) {
        advance(ref.owner,ref.record,payloads.getValue(ref.record),download.generations[ref.record],ref.revision)
    }
    association().record(download,review.plan.matches,review.plan.exceptions)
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
