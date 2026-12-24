# Independent review of refresh-android-catalogue

The baseline is proposal commit `c0e5956`.
The final review covers implementation through `698d1d7`, including the refresh tests, dialog and local task checklist.

## Regressions introduced by this change

No outstanding findings.
Both P2 findings from the first review are resolved.

### Resolved P2 — Preserve allocation history when catalogue references advance

Before refresh was introduced, local project maintenance retained allocation history because it left server references stable.
The first implementation changed catalogue references and caused the day context comparison to discard Undo and Redo.
Commit `698d1d7` filters catalogue references from the history compatibility check while retaining hidden work, activity and day checks and carrying forward the new context in `android/app/src/main/java/com/danhaywood/timesheetapp/TimelineDay.kt:80-86`.
The retirement case in `android/app/src/androidTest/java/com/danhaywood/timesheetapp/CatalogueRefreshTest.kt:89` exercises Undo and Redo with the updated inactive project.

### Resolved P2 — Handle unique client names across local and incoming catalogues

The first implementation could violate the existing unique client name index during a clean name swap or a collision with an offline rename, blocking unrelated updates.
Commit `c7a9659` defers colliding records and ambiguous dependants in `android/app/src/main/java/com/danhaywood/timesheetapp/CatalogueStorage.kt:100-120`.
It frees changing name keys inside the transaction before assigning their final values at lines 51–62.
The tests in `android/app/src/androidTest/java/com/danhaywood/timesheetapp/CatalogueStorageTest.kt:91-112` cover both cases, including the independent project update and stable client identities.

## Pre-existing defects

No independent pre-existing defects found.

## Verification and open questions

Static review traced the comparison, persistence, connection and UI paths against the active change, existing specifications and bootstrap design.
I rechecked the fixes and their regression tests and ran `git diff --check c0e5956` successfully.
The implementer reported that all 11 focused instrumentation tests passed at 135% font scale.
I did not independently run builds or device tests.
The manual testing pack was not yet present at this review checkpoint.
