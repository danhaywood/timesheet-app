# Independent review of sync-android-catalogue

The baseline is proposal commit `5ba50e4`, whose application tree matches `e8931ca`.
I reviewed through `64a73a4` and rechecked the uncommitted Android integration, recovery, UI, fixes and regression tests.
Locations refer to the rechecked working tree.

## Regressions introduced by this change

Both regressions are resolved.

### P1 Preserve the boundary between ticket deletion and recreation — resolved

The first integration could submit a newly created ticket as an update to the old server generation after deleting and immediately recreating the same number.
The previous refresh would have protected the edit.
`android/app/src/main/java/com/danhaywood/timesheetapp/SyncStorage.kt:137` now receives the distinct deletion and creation, so it holds the reused local key.
`android/app/src/androidTest/java/com/danhaywood/timesheetapp/SyncStorageTest.kt:66` checks that both operations survive without dispatch.

### P2 Allow independent downloads for a client awaiting permission — resolved

The initial implementation blocked a clean ticket download under a locally renamed client when permission was read-only.
The previous refresh allowed safe downloads under the existing parent.
`android/app/src/main/java/com/danhaywood/timesheetapp/SyncStorage.kt:183,205-207` distinguishes a blocked upload from unsafe identity.
`android/app/src/androidTest/java/com/danhaywood/timesheetapp/SyncStorageTest.kt:79` verifies that the rename stays pending and the new ticket downloads under the original client.

## Pre-existing defects

### P2 Keep evidence of same-number recreation — resolved for new edits

At baseline, consecutive ticket deletion and creation could coalesce because the intermediate values were both absent.
`android/app/src/main/java/com/danhaywood/timesheetapp/PendingEdit.kt:16-17` now preserves this boundary.
The upgrade cannot reconstruct a boundary already erased from the old queue.
The regression test above exercises new edits.

## Verification and open questions

The three original requirement gaps are resolved.

### P1 Deliver child deletions before their parent — resolved

The initial pass held the client for its last ticket and held that ticket for its client, blocking both.
`android/app/src/main/java/com/danhaywood/timesheetapp/SyncStorage.kt:141-142,182-183,216` permits a verified child deletion while the client awaits its children.
`android/app/src/androidTest/java/com/danhaywood/timesheetapp/SyncStorageTest.kt:93` checks the child precondition and the subsequent parent command after the receipt and fresh read.

### P2 Show a review for regressed history — resolved

`android/app/src/main/java/com/danhaywood/timesheetapp/CatalogueSync.kt:36-38` now returns a read-only review when the revision regresses within one restore history.
`android/app/src/main/java/com/danhaywood/timesheetapp/CatalogueDialog.kt:59,81` disables confirmation and explains the history issue.
`android/app/src/androidTest/java/com/danhaywood/timesheetapp/CatalogueSyncTest.kt:157` verifies the block.

### P2 Identify an uncertain command on partial failure — resolved

`android/app/src/main/java/com/danhaywood/timesheetapp/CatalogueSync.kt:57-61` records the outstanding target before dispatch and clears it only after verified processing.
`android/app/src/androidTest/java/com/danhaywood/timesheetapp/CatalogueSyncTest.kt:73` checks the detail after losing a response and the identical retry across restart.

I traced the working diff against baseline, read the contract and prior association design, reviewed the tests and ran `git diff --check -- android`.
The implementing agent reported passing focused tests.
I did not independently run builds, instrumentation or live uploads.
The manual test pack was absent during this review.
