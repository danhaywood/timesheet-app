# Catalogue association acceptance checks

## Setup

Open `android/` in Android Studio with JDK 25 and the Medium Phone API 37 emulator.
Use the [Android workflow](../../../../docs/android-agent-workflow.md#verify-catalogue-association-on-upgrade) to install both debug APKs.
Run each named method independently in Android Studio.
The test transport answers at `https://mini.example.ts.net` with synthetic data derived from [Dan's week of 14 December](../../../../contract/graphql/samples/mobile.response.json).
For UI inspection pause only the test thread at assertions so the main thread can draw.
For database checks pause before teardown and inspect the fixture database with Database Inspector.

```sql
SELECT state, owner FROM installation;
SELECT COUNT(*) AS associations FROM catalogue_identity;
SELECT record, generation IS NOT NULL AS verified, reason FROM catalogue_evidence ORDER BY record;
SELECT ordinal, record, client FROM catalogue_deletions ORDER BY ordinal;
SELECT sequence, operation, delivery FROM pending_edits ORDER BY sequence;
```

Never clear a personal installation for these checks.
Use the existing Pixel only for MT-9.
Spoken TalkBack output remains *unverified*.

## MT-1 — Review one authoritative catalogue

**Given** `AssociationUiTest.freshSetupUsesOnlyReviewedCatalogue` with a five-project week and a six-project catalogue.

**When** Check connection receives a catalogue error, retry with the successful reply and choose Get started after the service becomes unavailable.

**Then** the first attempt cannot install anything.
The reviewed count is six, the stored catalogue contains six projects and confirmation adds no request.
The association and all sixteen live generations are stored together.

Result:

## MT-2 — Upgrade all three installation states

**Given** `AssociationStorageTest.upgradeAllStates` with version 15 pending, legacy and installed stores including an offline project correction and a combined booking and ticket.

**When** the test opens each store at version 16, compare the state, baseline, queue and working day across migration.

**Then** the original data and operation IDs survive and no dataset identity has been invented.
Legacy stores remain available offline without association.

Result:

## MT-3 — Confirm only verified matches

**Given** `AssociationUiTest.reviewMissingThenRepeatOffline` with a saved BA-M-ESTUIX absent from the download and a server advertising write permission.

**When** you refresh, cancel, refresh again and rotate, inspect the reason before checking the acknowledgement and choosing Confirm association.

**Then** cancellation stores nothing and confirmation is disabled until acknowledgement.
Confirmation creates no request.
Offline relaunch opens Local, and another refresh retains BA-M-ESTUIX with an unresolved reason, no generation and zero pending edits.
Repeat at 135% text and verify that controls remain accessible by scrolling.

Result:

## MT-4 — Abandon a stale review

**Given** `AssociationUiTest.discardStaleAndInterruptedReview` with an installed store awaiting confirmation.

**When** you close and reopen the activity, request another review and remove the saved connection before confirmation.

**Then** the old candidate is gone, the stale confirmation offers retry and no association is committed.
A full OS process kill remains *unverified*.

Result:

## MT-5 — Protect local changes and roll back failure

**Given** `AssociationStorageTest.confirmationRollsBackAndChecksLocalInputs` with an exact initial match and a later local description edit.

**When** you submit the stale review, retry a fresh review with an injected failure writing evidence and then confirm again after removing the failure.

**Then** both failed attempts leave the association absent.
The successful retry protects the edited project and its queue entry, and duplicate confirmation cannot replay the write.

Result:

## MT-6 — Detect replacement and restore

**Given** `AssociationStorageTest.rejectReplacementAndRestore` with a known ticket deletion marker.

**When** the next snapshot omits that marker and changes either the dataset, the restore ID or neither.

**Then** replacement requires reconnection while restore or shortened history requires review.
The original marker, identity and five projects remain.
Run `CatalogueDownloadTest.ownerChangeRequiresReconnection` for the changed-owner response.
The changed-owner message on an actual screen remains *unverified*.

Result:

## MT-7 — Preserve a reused ticket

**Given** `AssociationStorageTest.retainTicketAndImportIndependentProject` with ticket 001 and a replacement generation at revision zero.

**When** you receive a matching deletion marker, the replacement and an unrelated project twice.

**Then** both refreshes defer the ticket, preserve its local UUID and store exactly one marker.
The independent project is imported once.

Result:

## MT-8 — Retain existing timeline behaviour

**Given** `CatalogueRefreshTest.keepBookingHistoryWhenItsProjectIsRetired` with a 09:00 TDA1 booking on an associated store.

**When** refresh retires the project, invoke Undo and Redo.

**Then** the booking disappears and returns while the project stays inactive.
Use `partialRefreshAndServerIsolation` separately to check the independent cached week and pending count.

Result:

## MT-9 — Live upgrade without a reset

**Given** the existing 24d.1b Pixel and the mini with the [catalogue query](../../../../backend/runbook-backend-deploy.md#catalogue-access-for-synchronisation) returning a complete authorised snapshot.

**When** you install the verified APK in place, open Local and choose More options → Refresh catalogue, compare the saved owner, origin, exceptions and pending count.
Confirm only after the operator verifies the server and acknowledges any unresolved records.
Reopen offline, then repeat the refresh online.

**Then** Local opens without a connection, previously saved work survives and only eligible changes download.
A missing BA-M-ESTUIX stays available locally if still absent.
No upload or grant is needed.

On 24 December 2026 the Pixel 6 Pro upgraded in place from 24d.1b without a reset.
The installed APK matched the tested debug build by SHA-256.
The operator confirmed Dan and the mini as the intended owner and server and chose to keep unresolved records locally.
The phone associated 17 matches with no new records and no upload.
Only project BA-M-ESTUIX was missing from the download.
Local showed that project and zero pending items both before the upgrade and after association.
After a force-stop, the operator confirmed that Local opened offline with zero pending items and BA-M-ESTUIX still visible.
Back online, Refresh catalogue reported zero added, zero updated and one deferred because BA-M-ESTUIX was missing from the download.
Local still showed BA-M-ESTUIX and zero pending items after the refresh.

Result:

## Coverage

MT-1 covers setup review and atomic installation.
MT-2 through MT-5 and MT-9 cover first association and disconnect safety.
MT-6 and MT-9 cover continuity and recovery.
MT-3 and MT-7 cover generation and deletion evidence.
MT-3 and MT-7 through MT-9 cover authorised Local refresh and stable record identity.
MT-2, MT-5, MT-6 and MT-7 exercise the Room change in `e35e71b`.
MT-1, MT-3, MT-4, MT-8 and MT-9 cover the interface and connection change in `1c5be6d`.
MT-2, MT-4 and MT-8 check existing behaviour for regressions.
