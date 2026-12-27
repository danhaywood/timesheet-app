# Android project order and favourites

## Setup

Open `android/` in Android Studio with JDK 25 and a disposable API 37 Medium Phone emulator at 1080 × 2400 and 420 dpi.
Use the working app with a disposable catalogue containing DSP projects TDA1 and TDA2, ECP projects BA_CM (ADM) and BA_CM (MNT), and HAL project CAUSEWAY.
Use the existing private Serve setup process and the disposable owner’s catalogue for sync exercises.
Use synthetic bookings only.
The examples below use fixture data from 27 December 2026.
For an existing fixture, find equivalent codes in Android Studio Database Inspector on `timesheet-identity.db`.
The preference file is in private installation storage.

```sql
SELECT p.id, p.code, p.name, c.code AS client, p.active, p.position
FROM projects p LEFT JOIN clients c ON c.id = p.clientId ORDER BY p.position;
SELECT operation, delivery, original, replacement FROM pending_edits ORDER BY sequence;
SELECT sequence, due FROM sync_state;
```

From `android/` run the following with the intended emulator serial.

```sh
./gradlew :app:assembleDebug :app:testDebugUnitTest :app:assembleDebugAndroidTest
adb -s emulator-5554 install -r app/build/outputs/apk/debug/app-debug.apk
adb -s emulator-5554 shell am start -W -n com.danhaywood.timesheetapp/.MainActivity
```

Run the named instrumented tests from the gutter for repeatable fault and sync fixtures.

## MT-1 — Identify projects and allocations

**Given** a fresh installation with TDA1 before the ECP codes in stored position order, leave all stars off.
**When** opening a working day and scrolling the right-hand palette, compare it with the query.
**Then** active codes appear once each in ascending code order with BA_CM (ADM) before BA_CM (MNT) before TDA1.
Stored positions and the original six-project sample order stay unchanged.
This also checks the sample regression.

Result:

## MT-2 — Manage favourites offline

**Given** an active TDA2 and TDA1, go offline, book an empty slot and scroll down the palette.
**When** searching Projects for TDA2, star it, clear the search, star TDA1, choose Done, rotate and restart offline.
**Then** TDA1 and TDA2 appear first exactly once with stars, in that order.
Unstar TDA1 and check that only TDA2 stays pinned and the grid retains its zoom and visible time.
Check Undo and Redo before restart.
Check that TalkBack identifies the action, code and checked state and that star taps leave the editor closed (spoken output *unverified*).

Result:

## MT-3 — Manage projects offline and preserve gestures

**Given** a starred TDA1 and an unassigned time range, double-tap the TDA1 tile.
**When** cancelling the form, assigning a fresh range by single tap and dragging a tile to another empty slot, inspect the resulting bookings.
**Then** double-tap opens only the editor, each assignment creates one booking and vertical palette scrolling creates none.
Create BRL for HAL and check it sorts after BA_CM (MNT) among ordinary projects while its stored position is appended.
This covers existing gesture and creation behaviour.

Result:

## MT-4 — Client projects and complete activity codes

**Given** TDA2 and CAUSEWAY starred, TDA1 ordinary and a booking on a now inactive project.
**When** opening DSP in Clients, then editing the booking and opening its project picker, compare both with the palette.
**Then** DSP lists TDA2 before TDA1 and excludes CAUSEWAY.
The picker retains the inactive assignment and lists all active choices in palette order.
Check long ECP codes at normal and enlarged text sizes and dismiss without changing the draft.
This checks inactive assignment and text layout regressions.

Result:

## MT-5 — Retirement, restoration and catalogue refresh

**Given** a starred TDA1 in a disposable catalogue, record its local ID and position.
**When** deactivating it on the web, syncing, reactivating it with a changed position and syncing again, inspect the palette and stored row.
**Then** the same project disappears and returns starred with the updated stored position.
Run SyncStorageTest.favouritesFollowIdentityThroughCatalogueChanges to check a verified deletion and replacement with the same name starts unstarred.

Result:

## MT-6 — Pending work and recovery

**Given** a disposable offline phone with a saved description edit awaiting delivery, record the queue and deadline using the setup queries.
**When** starring that project, compare the queries before reconnecting, then sync twice.
**Then** the preference preserves the queued operation, payload and deadline and the repeat pass uploads nothing.
Use CatalogueSyncTest.favouriteDoesNotRescheduleOrChangePendingPayload for the isolated delivery check.
Run ProjectManagerTest.failedStarPreservesOrderAndAllowsRetry to simulate unavailable preference storage, check the previous star state and retry after restoring access.
While a write is in progress, Done and Back keep Projects open so an error can be seen (manual timing check *unverified*).

Result:
