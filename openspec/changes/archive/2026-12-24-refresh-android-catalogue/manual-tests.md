# Manual acceptance for 24d.1b

## Setup

Open `android/` in Android Studio with JDK 25 and use a disposable Medium Phone API 37 emulator.
Follow the [Android workflow](../../../../docs/android-agent-workflow.md) to build and install both debug APKs.
Each method below creates private Room storage using [Dan's synthetic MyWeek](../../../../contract/graphql/samples/mobile.response.json) for 14 December 2026.
The test transport supplies the replies for `https://mini.example.ts.net` without contacting the mini.
Run each method separately in Android Studio and pause at its assertions to inspect the result.
For a visual walkthrough, set a breakpoint after a wait and suspend only the test thread.
Use short pauses while a request is pending to avoid test timeouts.
To repeat the UI checks from the terminal with the guide's adb and serial variables, run the following from `android/`.

```sh
pkg=com.danhaywood.timesheetapp
"$adb" -s "$serial" shell am instrument -w -e class "$pkg.CatalogueRefreshTest" \
    "$pkg.test/androidx.test.runner.AndroidJUnitRunner"
```

Use Database Inspector on the active test database before teardown to compare these results across refreshes.

```sql
SELECT code, id, clientId, active, position FROM projects ORDER BY code;
SELECT record, revision, payload FROM catalogue_baseline ORDER BY record;
SELECT sequence, operation, delivery, original, replacement FROM pending_edits ORDER BY sequence;
```

The API 37 UI tests ran at 135% text size.
Spoken TalkBack output remains *unverified*.

## Live check on 24 December 2026

The Pixel 6 Pro refreshed from the mini twice after an in-place upgrade.
The first refresh added one record, updated one and deferred BA-M-ESTUIX because it was absent from the download.
The second refresh added and updated nothing and reported the same deferral.
Local showed zero pending edits before and after both refreshes.

## MT-1 — Download from Local and repeat after restart

**Given** `CatalogueRefreshTest.refreshAcrossRotationThenRestart` with four clients, five projects and four tickets.

**When** Local → More options → Refresh catalogue starts, inspect progress, rotate during the delayed reply, allow the response and repeat after reopening.

**Then** the first request runs once, adds EXTRA, NEW and NEW-1 and updates TDA1.
The result shows three additions, one update, zero deferrals and zero pending edits.
The second refresh reports “Catalogue already up to date”.

Result:

## MT-2 — Keep the entire edited project

**Given** `CatalogueRefreshTest.partialRefreshAndServerIsolation` with a local TDA1 description and a cached week.

**When** you return from Server to Local and refresh against a web retirement and revised description.

**Then** three additions succeed, TDA1 is deferred with a reason and one operation remains pending.
The date and cached Server week survive.
Use `CatalogueStorageTest.protectMixedAndEarlierEdits` to check the original baseline and queued ticket plus activity payloads across two downloads.

Result:

## MT-3 — Preserve bookings and history

**Given** `CatalogueRefreshTest.keepBookingHistoryWhenItsProjectIsRetired` with a 09:00–10:00 TDA1 booking.

**When** refresh retires TDA1, invoke Undo and Redo.

**Then** the booking disappears and returns with its inactive project.
Use `CatalogueStorageTest.retireRestoreAndRepeat` to check restoration at revision 3, the original ticket 001 link, a stable queue and zero further writes on repeat.

Result:

## MT-4 — Recover from failed reads

**Given** `CatalogueRefreshTest.failedRefreshKeepsLocalWork` with denied access, unavailable service and malformed JSON in sequence.

**When** you choose Retry after each explanation and finally supply the original valid snapshot.

**Then** the catalogue stays usable, the final download reports no changes and editing remains available.

Result:

## MT-5 — Guard disconnected and migrated phones

**Given** `CatalogueRefreshTest.missingConnectionAndLegacyDoNotDownload` with a disconnected installation and a separate launch using the legacy marker.

**When** you request refresh from each state.

**Then** the first offers Connection and the second explains the absent baseline.
Neither makes a request or starts setup.

Result:

## MT-6 — Ignore stale downloads and protect unfinished edits

**Given** `CatalogueRefreshTest.lateDownloadCannotSurviveRebindingOrDisruptAnEditor` with a delayed reply.

**When** you disconnect, recheck the same address, release the old reply and try to refresh with a booking draft open.

**Then** all five original projects remain, the draft survives and only the original download and connection check ran.

Result:

## MT-7 — Roll back a partial update

**Given** `CatalogueStorageTest.rollbackThenRetry` with a trigger that rejects the baseline update.

**When** you inspect the failed transaction and retry after dropping the trigger.

**Then** the failure leaves five projects and the original baseline.
Retry applies the three additions without queueing edits.

Result:

## MT-8 — Handle client name collisions

**Given** `CatalogueStorageTest.deferClientNameCollisionAndItsNewDependants` with UNUSED renamed locally to Extra.

**When** a different client EXTRA arrives with that name, a project and a ticket.

**Then** all three records are deferred, UNUSED keeps its local name and TDA1 still updates.
Run `swapCleanNamesWithoutReplacingClients` separately to check a clean exchange of the DSP and ECP names retains both UUIDs.

Result:

## MT-9 — Keep Server Refresh separate

**Given** `ConnectionDialogTest.compareWithoutChangingLocalWork` with the synthetic Sunday preview.

**When** switching sources, inspect both menus and use the Server toolbar Refresh.

**Then** only Local offers Refresh catalogue and Server refresh leaves the working records and pending operations unchanged.
Direct visual inspection of the Server overflow and precise scroll retention after catalogue refresh are *unverified*.

Result:

## MT-10 — Distinguish missing records from invalid revisions

**Given** a fresh synthetic installation in the debugger at the start of `CatalogueRefreshTest.failedRefreshKeepsLocalWork`.

**When** you replace its first 403 reply with a 200 reply using the sample JSON with the unused OLD project omitted and run the first refresh.

**Then** OLD remains stored with its original aliases and revision and appears as missing in the result.
In a separate run, retain OLD and change only TDA1's description at its original revision.
The whole refresh should fail validation and preserve the baseline.
These two scenarios are covered by comparison tests and *unverified* through the UI.

Result:

## Coverage

MT-1, MT-5 and MT-6 cover requesting an authorised catalogue from Local.
MT-1, MT-3, MT-7 and MT-8 cover applying clean records by stable identity.
MT-2, MT-8 and MT-10 cover deferred reconciliation.
MT-1, MT-2 and MT-4 through MT-7 cover reporting and recovery.
MT-1, MT-2 and MT-9 cover switching timeline sources.
MT-2, MT-3, MT-6 and MT-9 check existing behaviour for regressions.
MT-1 through MT-6 and MT-9 cover the Local timeline behaviour change in `698d1d7`.
