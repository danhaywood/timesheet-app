# Android catalogue sync acceptance checks

## Setup

Open `android/` in Android Studio with JDK 25 and a disposable Medium Phone API 37 emulator.
Follow the [Android guide](../../../../docs/android-agent-workflow.md#verify-manual-catalogue-sync) to select the emulator explicitly and install the debug and test APKs.
Run each named instrumentation method independently from Android Studio.
The tests use private Room files and synthetic replies based on [Dan's sample week](../../../../contract/graphql/samples/mobile.response.json).
Pause the test thread before fixture teardown to inspect the working app or use Database Inspector.
Check the following queries before and after a step as appropriate.

```sql
SELECT sequence, operation, delivery FROM pending_edits ORDER BY sequence;
SELECT record, operation, outcome FROM catalogue_attempt ORDER BY rowid;
SELECT logical, record, outcome FROM catalogue_resolution;
SELECT record, field, local, web FROM catalogue_correction ORDER BY id;
SELECT record, revision FROM catalogue_baseline ORDER BY record;
SELECT record, generation, reason FROM catalogue_evidence ORDER BY record;
SELECT code, description, active FROM projects ORDER BY code;
```

Only MT-10 uses the personal Pixel and private mini.
Never clear either database.
Spoken TalkBack feedback remains *unverified*.

## MT-1 — Upgrade and resume a mixed save

**Given** SyncJournalTest.upgradeAndResumeMixedSave prepares Room 16 with TDA1, a 09:00 booking and ticket NEW-2 in one save.

**When** open the upgraded database, dispatch the ticket, try a simulated acknowledgement and restart before delivering the real receipt twice.

**Then** the association and queue identity survive, the simulation retires nothing, one ticket resolution exists and one logical booking edit remains.

Result:

## MT-2 — Associate a prior installation

**Given** AssociationUiTest.reviewMissingThenRepeatOffline has a baseline containing BA-M-ESTUIX with no corresponding download.

**When** choose Local → More options → Sync, cancel once, reopen, rotate, acknowledge the missing project and confirm the server.

**Then** the initial confirmation sends no commands, the project stays local across restart and Details explains the missing download on repeat.

Result:

## MT-3 — Show competing and independent edits

**Given** SyncStorageTest.preserveCorrectionAndIndependentColour edits TDA1 to description Phone and colour #123456 while the web sets description Web.

**When** run two read-only passes and prepare a command with permission.

**Then** the description is Web, the local colour survives, the earlier description appears once in history and the command targets revision 2 with both values.

Result:

## MT-4 — Check Local status and Server isolation

**Given** CatalogueRefreshTest.partialRefreshAndServerIsolation opens the week of 14 December 2026 and changes the TDA1 description to Local.

**When** visit Server, switch back, sync, inspect Details and open correction history through Saved locally.

**Then** the server week and selection survive, the pending count is zero and history shows both Local and Web.
Repeat at 135% font scale and restore the original scale afterwards.

Result:

## MT-5 — Protect an earlier ticket identity

**Given** SyncStorageTest.keepTicketRecreationSeparate selects an existing unused ticket in the sample.

**When** remove it and recreate its number under the same client with title Replacement, then compare with write permission.

**Then** both operations stay pending, the result identifies number reuse and no update is sent to the original generation.

Result:

## MT-6 — Order dependent deletions

**Given** SyncStorageTest.deleteChildBeforeParent prepares client EXTRA with its sole ticket NEW-1 and no projects.

**When** remove the ticket and client offline, sync, acknowledge the ticket and read the new snapshot.

**Then** the ticket deletion references the verified EXTRA version and the next command deletes the client.

Result:

## MT-7 — Recover partial delivery

**Given** CatalogueSyncTest.publishUnusedProjectThenRecoverPartialPass queues unused project EXAMPLE and a TDA1 edit.

**When** accept EXAMPLE, lose the next reply, correct EXAMPLE on the web, retry and repeat.

**Then** EXAMPLE is accepted once, the partial summary identifies TDA1 as uncertain, the correction reaches the same local project and the last pass issues no command.

Result:

## MT-8 — Preserve uncertain work during recovery

**Given** CatalogueSyncTest.mismatchedReceiptAndChangedHistory has a pending TDA1 command and a response carrying the wrong UUID.

**When** change the restore identifier, confirm the recovery review, sync again and then replace the dataset.

**Then** the original attempt stays uncertain, no old command is replayed and the replacement requires reconnection.

Result:

## MT-9 — Verify a safe repeat

**Given** CatalogueRefreshTest.refreshAcrossRotationThenRestart has three new records and one updated project.

**When** start Sync, request it again while waiting, rotate, allow the response, restart and sync again.

**Then** one initial read applies four downloads and the repeat reports the catalogue up to date without pending work.

Result:

## MT-10 — Rehearse the Pixel and mini

**Given** the [mini catalogue query](../../../../backend/runbook-backend-deploy.md#catalogue-access-for-synchronisation) on 26 December 2026 returned 13 projects, no BA-M-ESTUIX and writable false.
Check again before testing and verify the existing owner, pending changes and permission with the operator.

**When** install the tested APK in place, run Sync read-only and inspect Details.
Only with operator approval of all outgoing edits and an explicit Wicket grant, create an unused test project with an agreed unique code, sync, check it in Wicket, change its description there, then sync twice.
Restore the prior grant and check Local after an offline restart.

**Then** any missing BA-M-ESTUIX stays available, the new project appears once on both devices and its corrected description survives restart.
The final repeat makes no changes and any pending bookings remain pending.

On 26 December 2026 the Pixel 6 Pro upgraded in place and the installed APK matched the tested build by SHA-256.
The mini returned a complete read-only catalogue immediately before Sync.
The Pixel reported zero uploads, zero downloads and one unresolved project.
Details identified BA-M-ESTUIX as missing from the download.
Local still displayed BA-M-ESTUIX and zero pending edits after closing the summary.

The operator authorised a temporary Wicket grant and a dedicated project under Home.
Android saved TST26 with description “Pixel sync test” and the pending count rose from zero to one.
With the grant enabled, Sync reported one upload and zero downloads.
The grant was revoked immediately after upload and MyCatalogue confirmed writable false and one TST26 at revision 1.
Wicket changed the description to “Web correction TST26” at revision 2.
The Pixel downloaded one change and displayed the corrected description under the same code and client.
Repeating Sync reported zero uploads and zero downloads with only BA-M-ESTUIX unresolved.
Wicket deactivated TST26 at revision 3 to keep it out of the active palette.
MyCatalogue confirmed 14 projects including inactive TST26 and writable false.
The Pixel downloaded that change and Local showed zero pending edits and BA-M-ESTUIX.
After a force-stop, the operator reopened Timesheet offline and confirmed zero pending edits and inactive TST26 with the description “Web correction TST26”.

Result:

## Coverage

MT-1 and MT-5 cover pending feedback, isolation and migration.
MT-2 and MT-8 cover association and dataset continuity.
MT-2, MT-4 and MT-9 cover authorised Local requests and switching timeline sources.
MT-3 through MT-6 cover reconciliation, protected records, retention and correction history.
MT-6 through MT-10 cover reliable delivery, partial results and recovery.
MT-1 checks the Room migration in `07c843c`, MT-5 checks ticket coalescing in `faea426` and MT-2, MT-4 and MT-9 check the Local action and UI integration in `87a5a6d`.
MT-2, MT-4 and MT-9 also check established association, rotation and preview behaviour.
