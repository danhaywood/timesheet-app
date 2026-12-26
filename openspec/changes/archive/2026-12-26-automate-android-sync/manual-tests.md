# Android automatic sync acceptance

## Setup

Open `android/` in Android Studio with JDK 25 and a disposable API 37 emulator.
Use an isolated backend with Dan, TDA1 and WI#001 from the weekly editor examples and its own private Serve address.
Use the emulator for mutations, interrupted requests and restore exercises.
Use the Pixel only with both grants off and an empty queue.
On 26 December 2026 the Pixel database was associated with `https://dans-mac-mini-ubuntu.tail480ec.ts.net` and contained the retained project BA-M-ESTUIX.
Check current data with Database Inspector on `timesheet-identity.db` using the following queries.
Use the Android Studio background task inspector for WorkManager and the disposable server request log for timing and operation IDs.

```sql
PRAGMA user_version;
SELECT * FROM catalogue_identity;
SELECT * FROM sync_state;
SELECT sequence, operation, delivery, replacement FROM pending_edits ORDER BY sequence;
SELECT record, reason FROM catalogue_evidence WHERE reason IS NOT NULL;
SELECT operation, outcome FROM catalogue_attempt;
SELECT operation, outcome FROM activity_attempt;
SELECT * FROM activity_feed;
```

From `android/` run the following with the emulator serial substituted as needed.
Run individual named instrumented methods using Android Studio's gutter to reproduce fault injection with isolated Room databases.

```sh
./gradlew :app:assembleDebug :app:testDebugUnitTest :app:assembleDebugAndroidTest
adb -s emulator-5554 install -r app/build/outputs/apk/debug/app-debug.apk
adb -s emulator-5554 shell am start -n com.danhaywood.timesheetapp/.MainActivity
```

## MT-1 — Upgrade, storage and Local status

**Given** a connected Room 18 phone with an existing activity cursor, no pending work, both grants off and an unmatched project.
**When** upgrading in place, launch Local and tap its status after the first pass.
**Then** Room is at 19 and preserves identity and the retained project.
Local opens before the network completes and changes to Synced with a time without opening a dialog.
Both channels show read-only, full timestamps and zero pending or blocked edits.
Inspect discrepancies for the project, confirm device persistence and check that database backup exclusions still cover the database (transfer exercise *unverified*).

Result:

## MT-2 — Connection and association continuity (regression)

**Given** an unassociated upgraded installation, try an HTTP address then a valid private Serve origin through About → Connection.
**When** checking twice, inspecting Local → Sync, cancelling and reopening the review, inspect the request log.
**Then** the invalid origin generates no traffic, a single explicit check reads MyWeek and Sync reads MyCatalogue without mutations.
Unverified or incomplete responses leave the installation unchanged.
Association requires confirmation and preserves unmatched records.
The debug sample never joins this process.

Result:

## MT-3 — Committed work and lifecycle

**Given** an associated emulator with empty queue and both test grants enabled.
**When** saving TDA1 at 09:00–10:00 on an empty date, edit the note 22 seconds later.
**Then** the second deadline replaces the first and delivery becomes due after another 30 seconds.
Undo and Redo move the deadline while drafts and incoming changes leave it alone.
Pressing Home with work pending requests prompt delivery even from Server.
Resume with fresh empty state skips a pass, while pending work or freshness older than five minutes triggers one.
Inspect the hourly connected job (real hourly firing and wall-clock timing *unverified*).

Result:

## MT-4 — Single delivery and safe editing

**Given** a delayed catalogue response in CatalogueRefreshTest or the disposable backend.
**When** joining a worker with Sync now, rotating, starting an edit during a delayed reply or disconnecting and reconnecting to the same address, inspect the queue.
**Then** callers share one exchange, drafts survive and stale responses cannot commit.
A later save keeps its own deadline.
Cancel a manual download on an idle device and verify no new deadline appears.
Run SyncCoordinatorTest and the failed save cases in WorkingTimelineUiTest to check local recovery takes priority.

Result:

## MT-5 — Interrupted mixed delivery and independent grants

**Given** disposable data with a new ticket WI#993 and a TDA1 booking using it.
**When** allowing catalogue writes only, sync, enable activity writes on the fixture, drop the first booking reply after commit and restart offline.
**Then** the catalogue result survives separately and the logical save remains pending once.
Reconnect and verify byte-identical replay with the same operation before any later web correction.
Expire the cursor using ActivityDeliveryTest.expiredCursorReadOnlyThenUnsupported and verify snapshot fallback.
Repeat a successful pass and check no extra writes occur.

Result:

## MT-6 — Correct a blocked booking

**Given** a disposable installation retaining BA-M-ESTUIX after association, book it from 09:00 to 10:00 on Monday and book TDA1 independently on Tuesday.
Use SyncCoordinatorTest.missingProjectOnlyBlocksItsDependants for the equivalent isolated storage check.
**When** delivering the eligible booking, tap Local status, inspect Blocked and open the other booking by date.
Change only its project to TDA1 and save.
**Then** the outstanding count covers the remaining save once and the missing project keeps its identity.
An unchanged invalid request stays held while a corrected request uses a new operation and retains the old receipt.
Use CatalogueRefreshTest.reviewBookingAcrossDatesAndRejectStaleSelection to verify stale selections cannot open a replaced item.
The combined manual editor-to-upload path is *unverified*.

Result:

## MT-7 — Reporting, history and Server isolation (regression)

**Given** two overlapping web bookings and a competing correction in the disposable dataset.
**When** syncing, inspecting correction history and reporting warnings, then toggling phone and cloud repeatedly, check the selected date and zoom.
**Then** the web correction wins, warnings stay separate with zero pending and Server refresh issues only a week read.
Check accessible source labels, overflow menus, percentage after zoom and the two rows at default Pixel width.
Repeat with enlarged text and confirm the controls remain accessible.

Result:

## MT-8 — Restore and failed connectivity

**Given** an associated offline emulator with one pending edit and a disposable backend.
**When** restarting offline, restore connectivity with the service unavailable, then restore the service with a different restore identity.
**Then** transient failures back off, manual Sync remains available and automatic application pauses for explicit review.
Confirming recovery preserves uncertain work and sends no commands.
A different owner requires reconnection.
Use AssociationUiTest and ActivityDeliveryTest.reviewedRestoreRequiresMatchingActivityEvidence for isolated coverage.
An actual database restore during background execution is *unverified*.

Result:
