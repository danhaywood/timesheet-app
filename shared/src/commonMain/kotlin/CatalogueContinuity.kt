package timesheet.shared

data class CatalogueIdentity(val origin: String, val ownerId: String, val datasetId: String, val restoreId: String) {
    init {
        require(origin.startsWith("https://") && listOf(ownerId, datasetId, restoreId).all(uuid::matches))
    }
}

enum class CatalogueDecision { CONFIRM_FIRST_ASSOCIATION, RECONNECT, REVIEW, READY }

/** Pure comparison only. Confirmation, persistence and the pending queue belong to the caller. */
fun CatalogueIdentity.compareBaseline(
    savedOrigin: String, savedOwner: String, savedDataset: String?, savedRestore: String?,
    unresolvedOrRegressed: Boolean
): CatalogueDecision = when {
    origin != savedOrigin || ownerId != savedOwner || savedDataset != null && datasetId != savedDataset ->
        CatalogueDecision.RECONNECT
    unresolvedOrRegressed -> CatalogueDecision.REVIEW
    savedDataset == null && savedRestore == null -> CatalogueDecision.CONFIRM_FIRST_ASSOCIATION
    savedDataset == null || restoreId != savedRestore -> CatalogueDecision.REVIEW
    else -> CatalogueDecision.READY
}
