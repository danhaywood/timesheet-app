# Android catalogue setup acceptance checks

## Setup

Open `android/` in Android Studio with JDK 25 and a Medium Phone API 37 emulator.
Follow [the disposable store guide](../../../../docs/android-agent-workflow.md#verify-first-launch-on-a-disposable-store) to build and install both APKs and select the emulator serial.
The interactive command runs `FirstLaunchTest#confirmAndCheckOfflineRelaunch` with `-e walkthrough true`.
It injects [the synthetic MyWeek response](../../../../contract/graphql/samples/mobile.response.json) for the week of 14 December 2026 at `https://mini.example.ts.net`.
No personal credentials or device reset are needed.
Start a fresh test for each scenario.
For scripted checks, run the named method from Android Studio and pause at its assertions to inspect the local state.
For database checks, select the test's UUID-named database in Database Inspector while Room is open.

```sql
SELECT state, owner FROM installation;
SELECT record, revision, format, payload FROM catalogue_baseline ORDER BY record;
```

Expectations marked *unverified* need a separate manual check.

## MT-1 — Fresh installation and sample isolation

**Given** the interactive fixture before any check, with no network access required.

**When** you select **Try sample data**, edit a sample allocation, scroll away and back, then use **Back to setup** and reopen the sample.

**Then** the edit lasts only for the first sample session.
Setup still offers Tailscale guidance and a Serve address.
The fixture records zero calls and Room stays pending with no queued work.
The full sample edit and return sequence is *unverified* manually.

Result:

## MT-2 — Review, confirm and capture offline

**Given** the interactive fixture with TalkBack enabled and text at 130%.

**When** you use **Check connection**, move focus through the review, rotate, return to portrait and choose **Get started**, then tap a free slot and assign TDA2.

**Then** the review shows Dan, start and end times, 15 minutes, four clients, five projects and four tickets.
The notice explains that bookings stay on the phone.
Local opens empty on today's date.
The fixture reopens the app with service unavailable and shows the saved booking with only one total request.
Spoken output and a date rollover during review are *unverified*.

Result:

## MT-3 — Failed checks and abandoned reviews

**Given** the 401 response in `FirstLaunchTest.retryAndChangeServer`.

**When** you inspect the error, retry with the successful reply and choose **Change server**.

**Then** the error prevents confirmation and the successful review can be discarded.
The field becomes editable and the saved connection clears.
Use `BackendConnectionTest.cancelledSetupCannotPublishLateResponse` to check that a cancelled reply cannot restore review.

Result:

## MT-4 — Restart or changed binding before confirmation

**Given** the verified Dan review in `FirstLaunchTest.restartBeforeConfirmationRequiresAnotherCheck` or `changedBindingInvalidatesConfirmation`.

**When** you relaunch before confirming or replace the stored binding before accepting the review.

**Then** reopening shows the saved address with no confirmation action until another explicit check.
A stale review cannot populate the database.
A full OS process kill is *unverified*.

Result:

## MT-5 — Complete baseline and repeat installation

**Given** the synthetic week in `InstallationTest.installOnceAndKeepOfflineChanges`.

**When** you inspect the first installation, edit TDA1 to “Offline”, reopen and repeat installation.

**Then** Dan owns the installed store and the 13 catalogue records retain their original revisions and values.
Compare aliases and references with `SetupCatalogueTest.stableProjection`.
The initial queue and Sunday 20 December entries are empty.
The offline edit and its pending work survive the repeat.

Result:

## MT-6 — Interrupted installation

**Given** the inactive projects and failing installation marker in `InstallationTest.failedMarkerRollsBackAndAllowsRetry`.

**When** you inspect the database after failure and again after retry.

**Then** the failed transaction leaves a pending, empty store.
Retry installs the complete catalogue including inactive records.

Result:

## MT-7 — Protect an inconsistent store

**Given** the absent installation marker in `FirstLaunchTest.missingMarkerCannotOpenOrOverwriteTheStore` or the existing rows in `InstallationTest.rejectUnexpectedRows`.

**When** you open the damaged store or attempt installation over existing data.

**Then** the missing marker offers local retry and blocks capture and setup.
Unexpected rows survive the rejected installation.

Result:

## MT-8 — Preserve existing installations

**Given** the version 12, 13 and 14 stores in `ProjectStorageTest`.

**When** you run the three version-prefixed upgrade methods and `FirstLaunchTest.legacyStoreKeepsOfflineAccessWithoutClaimingABaseline`.

**Then** existing projects, references and work survive migration.
Legacy installations open offline without inventing an agreed baseline or requiring setup.

Result:

## MT-9 — Disconnect and compare sources

**Given** the confirmed store in `FirstLaunchTest.reviewAndRestartOffline` and the comparison fixture in `ConnectionDialogTest.compareWithoutChangingLocalWork`.

**When** you disconnect after saving “Offline”, reopen, try denied and wrong-owner replies, then use the comparison fixture to switch between Local and Server.

**Then** the saved entry remains editable through connection failures.
Server stays read-only and switching sources preserves local work.

Result:

## Coverage

MT-1 and MT-7 cover fresh setup and storage recovery.
MT-2 through MT-4 cover verified review.
MT-5 through MT-7 cover atomic installation and durable initialisation.
MT-8 covers project upgrades and catalogue alignment.
MT-2, MT-5 and MT-9 cover offline work.
MT-1 checks sample display and session edits for regressions.
MT-8 and MT-9 check existing storage and timeline switching for regressions.
MT-5 through MT-8 exercise Room changes in `4db4225`.
MT-1 through MT-4 and MT-7 through MT-9 exercise startup changes in `79b9674`.
