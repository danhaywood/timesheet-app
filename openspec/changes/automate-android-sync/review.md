# Review of automate-android-sync

Compared proposal `dff9622` and implementation through `78e595d` with parent `6450e62` on main.
Rechecked the original findings from `a0a4e36` after autosquash, including the lifecycle test and local changes to tasks.md and manual-tests.md.

## Regressions introduced by this change

No outstanding regressions.

### P1 Honour cancellation before manual delivery — resolved

Before automation, cancelling an in-flight manual download ended that request without applying it.
The initial implementation recorded an immediately due automatic pass before downloading, so cancellation could trigger a second exchange.
At `android/app/src/main/java/com/danhaywood/timesheetapp/SyncCoordinator.kt:77-86` automatic recovery intent now starts after download and the transition to application.
See `android/app/src/androidTest/java/com/danhaywood/timesheetapp/SyncCoordinatorTest.kt:123` for cancellation coverage.

## Pre-existing defects

No independent pre-existing defects identified.

## Verification and open questions

Static review covered the proposal, design, deltas, task list, existing pending-edit and catalogue refresh specs, prior activity sync proposal, implementation, tests and the eight manual scenarios.
No builds, emulator runs or live device checks were performed by the reviewer.
MT-6 now distinguishes the interactive disposable installation from the isolated Room check.
The implementer reported 39 affected instrumentation checks passing after the mixed-save encoding fix.
The following four new requirement gaps are resolved in the reviewed code.

### P2 Allow background delivery after viewing Server — resolved

The preview guard initially blocked delivery after pressing Home with Server selected.
At `android/app/src/main/java/com/danhaywood/timesheetapp/SyncSchedule.kt:92-93,117-119` it now applies only in the foreground and retains the editing guard.

### P2 Retire stale reasons when correcting or reverting a rejected booking — resolved

Previously a corrected offline booking could still show as invalid, and reverting the creation could turn its orphan entry key into a catalogue discrepancy.
At `android/app/src/main/java/com/danhaywood/timesheetapp/PendingStorage.kt:165-172,186-190` edits clear superseded reasons.
At `android/app/src/main/java/com/danhaywood/timesheetapp/Outstanding.kt:41-44` remaining activity issues are separated from catalogue evidence.

### P2 Count the corrected part of a mixed save once — resolved

The single-target check originally included resolved ticket parts, causing a rejected booking correction to count twice.
At `android/app/src/main/java/com/danhaywood/timesheetapp/PendingStorage.kt:195-212` correction now considers unresolved parts and preserves the accepted ticket journal.
Runtime verification exposed a remaining error at `b9bfb60` where the filtered row stored nested records as JSON strings.
At `78e595d`, lines 9–10 and 201–202 of the same file reuse the pending queue encoder so the decoder receives nested objects.
See `android/app/src/androidTest/java/com/danhaywood/timesheetapp/SyncCoordinatorTest.kt:193` for the replacement case.

### P2 Refresh connectivity after successful manual sync — resolved

Previously an offline resume followed by reconnection and successful manual sync could still show Offline until the next automatic check.
The observer at `android/app/src/main/java/com/danhaywood/timesheetapp/SyncSchedule.kt:96-102` now refreshes connectivity when the shared exchange completes.
