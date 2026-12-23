# 24c.5a manual checks

## Setup

Use Java 21 at the worktree root, with Android Studio pointed at `android/` and an API 36 or 37 disposable emulator for device checks.
The initial checks use local fixtures and require no device, credentials or live database.
For desktop scenarios use a fresh demo per check following [Connected weekly editor](../../../../backend/README.md#connected-weekly-editor).
Open http://127.0.0.1:8080/ and sign in through Wicket as `owner` with `local-demo`.
For Android use a disposable API 37 emulator and run the debug app from Android Studio with airplane mode enabled.
Use [targeted instrumentation](../../../../docs/android-agent-workflow.md) if another device is connected.
The release starts with fresh stores and never imports MT-3.
The following manual interactions are *unverified* unless recorded by the tester.

## MT-1 Independent catalogue initialisation

Covers stable catalogue identity and matching independent starter records.

**Given** the four clients and thirteen projects in [starters.tsv](../../../../contract/identity/starters.tsv), including ECP’s two abbreviated codes.

**When** running `mvn -f backend/pom.xml -Dtest=AdministrationTest,BusinessKeysTest -Dsurefire.failIfNoSpecifiedTests=false test` and then `./gradlew :app:testDebugUnitTest --tests '*BusinessKeysTest'` from `android/`.

**Then** both initialisations match every row and BA-CM (MAINT) and BA-CM (ADMIN) resolve to BA-CM (MNT) and BA_CM (ADM) respectively.

Result:

## MT-2 Ticket number parsing

Covers canonical activity membership, interactive ticket entry and global ticket identity.

**Given** [examples.tsv](../../../../contract/identity/examples.tsv) with literal 001, prefixed WI#001, numeric entry and Unicode expansion.

**When** running `mvn -f backend/pom.xml -Dtest=BusinessKeysTest -Dsurefire.failIfNoSpecifiedTests=false test` and then `./gradlew :app:testDebugUnitTest --tests '*BusinessKeysTest'` from `android/`.

**Then** literal membership retains both distinct numbers, interactive entry expands 001 once and invalid examples fail validation on both platforms.
The two-client example exercises duplicate key detection only.
Enforcement during catalogue writes remains *unverified*.

Result:

## MT-3 Historical time and retry data

Covers the source examples for preserving historical time and recovering offline work and retries.

**Given** the [legacy fixture](../../../../contract/identity/legacy.json) for 20 December 2026, including a retired project, December preview, two pending edits and a stored receipt.

**When** running `mvn -f contract/pom.xml -Dtest=LegacyIdentityTest test` and inspecting the fixture’s days, pending rows and receipt.

**Then** the timed hour retains 3600 seconds and the retired project’s unscheduled eight hours have a 7200 and 21600 second breakdown.
The pending rows remain ordered, the inverse snapshot matches the waiting edit’s original and the receipt refers to the accepted operation.

Result:

## MT-4 Fresh installation and catalogue edits

Covers the requirements in [timesheet-identity-migration](specs/timesheet-identity-migration/spec.md), [client-management](specs/client-management/spec.md), [project-management](specs/project-management/spec.md).

**Given** a new Android installation and the demo server with DSP and ECP.

**When** you create Example Ltd with code EX and Analysis with code AN under EX in each editor.
Rename both, search for AN, cancel a colour edit, attempt to change the client and reuse the codes, then reopen Android.

**Then** names change, both codes remain read-only after creation, the colour and assignment remain intact and no code can be reused.
An unused client can be removed but its code stays reserved.
Retired projects retain past work.

Result:

## MT-5 Capture before reconciliation

Covers the requirements in [timesheet-domain](specs/timesheet-domain/spec.md), [weekly-web-timeline](specs/weekly-web-timeline/spec.md), [client-ticket-prefix](specs/client-ticket-prefix/spec.md).

**Given** Dan with a free hour on 21 December 2026 and DSP prefix WI#.

**When** you book TDA1 from 09:00 to 10:00, add 1234567 and WI#1234568, save and reload.
Remove one number, reload, then clear the last number.

**Then** the two-ticket hour contributes 3600 seconds once and needs review.
A single ticket makes the whole hour ready and clearing it restores the missing-ticket indication.
Untagged ECP work is ready.

Result:

## MT-6 Offline membership, deletion and history

Covers the requirements in [activity-tickets](specs/activity-tickets/spec.md), [daily-timeline](specs/daily-timeline/spec.md), [monthly-totals](specs/monthly-totals/spec.md).

**Given** a free 09:00–10:00 on 2 November 2026 under TDA1 on Android.

**When** you add WI#001 and WI#0010, edit a shared title through TDA2 and attempt to delete the first ticket.
Remove it, undo, redo, inspect both monthly views and restart.

**Then** deletion is blocked by exact references including recoverable edits, the title is shared across DSP projects and each monthly view counts 60 minutes once.
Undo restores both numbers and redo leaves WI#0010 after restart.

Result:

## MT-7 Restart and retry

Covers the requirements in [pending-edits](specs/pending-edits/spec.md), [local-timesheet-storage](specs/local-timesheet-storage/spec.md).

**Given** the disposable Room fixtures in PendingStorageTest, WeekStorageTest and ProjectStorageTest.

**When** you run these classes on the emulator, including the stale and failed writes and the database reopen cases.

**Then** catalogue changes and bookings are atomic and duplicate retries do not duplicate operations.
Waiting, dispatched and conflicted operations retain their UUIDs, byte content, order and dependencies.
Empty saved dates and exact revisions survive.

Result:

## MT-8 Period identity and stale review

Covers the requirements in [invoicing-periods](specs/invoicing-periods/spec.md).

**Given** the demo December ECP period and an Andi preview for 7 December.

**When** you change the period start to 2 December in another tab, attempt confirmation, then attempt a conflicting start date with another existing period.

**Then** the reviewed import is refused and the period is reachable under the new start with its in-range work.
The conflicting edit leaves the dates and references unchanged.

Result:

## MT-9 Seb's repeated ticket

Covers the requirements in [seb-dsp-timesheet-import](specs/seb-dsp-timesheet-import/spec.md).

**Given** the DSP period containing 7 December 2026 and the tab-separated 00123 example in the [backend guide](../../../../backend/README.md).

**When** you preview both rows, inspect the week before confirmation, confirm once and preview the same rows again.
Repeat in a clean demo with the resulting number already owned by ECP.

**Then** preview writes nothing and confirmation creates two separate unscheduled activities totalling eight hours.
Repetition matches the saved work and the global collision blocks the entire batch.

Result:

## MT-10 Andi's minute precision

Covers the requirements in [andi-ecp-timesheet-import](specs/andi-ecp-timesheet-import/spec.md).

**Given** the December ECP period and a four-cell tab-separated row containing 2026-12-07, 09:01, 09:29 and 00:28.

**When** you rename BA-CM (MAINT) without changing its code, preview the row, confirm and reload Andi’s week.

**Then** the project with code BA-CM (MNT) receives one 1680-second activity starting at 09:01 with no tickets.
A repeat review finds the original booking.

Result:

## MT-11 Scoped weekly exchange and isolated mapping

Covers the requirements in [timesheet-sync-contract](specs/timesheet-sync-contract/spec.md), [shared-week-dtos](specs/shared-week-dtos/spec.md), [android-week-mapping](specs/android-week-mapping/spec.md).

**Given** the [three captured queries](../../../../contract/graphql/README.md), including the Dan fixture and an untouched Android working store.

**When** you run PersistedWeekTest in the backend, JVM and WasmJS tests in shared and AndroidWeekTest in Android.
Compare the selected catalogue and dates with the [canonical examples](../../../../contract/week.md).

**Then** each owner receives seven dates, the authorised catalogue, correct persisted flags and exact durations and revisions.
Invalid or incorrectly scoped responses are rejected and fixture mapping writes nothing to the working database.

Result:

## MT-12 Conflicts, transfers and replay

Covers the requirements in [timesheet-web-api](specs/timesheet-web-api/spec.md).

**Given** two adjacent DSP bookings under Dan with WI#001 on the first and the same week open in two tabs.

**When** you change the destination in one tab and attempt a transfer from the stale tab.
Refresh and transfer again, replay the accepted Save request from the network panel, then reuse its operation UUID with altered content.
Attempt to delete WI#001 through Wicket.

**Then** the stale transfer changes neither side, the fresh transfer moves only the number and replay returns the same receipt.
Changed content is rejected and deletion remains blocked.
Omitting ticketNumbers preserves membership, an empty list clears it and null fails atomically.

Result:
