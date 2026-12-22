# Review of align-android-timesheet-domain

The baseline is proposal `859171a`, following archive `4cf2872`.
I reviewed Android commits `0177d8f` and `ea2c7bb`, including schema 11 and the new tests.
Local scope included the task updates and manual testing pack.

## Regressions introduced by this change

No open findings.

### Resolved P2 — Preserve legacy link signatures when another day has server references

The initial implementation in `1fb48d7` added an explicit null amount to every unallocated link whenever the database contained any server reference.
This prevented an inverse edit from matching a waiting version 10 creation at `android/app/src/main/java/com/danhaywood/timesheetapp/PendingEdit.kt:16`, leaving two operations in the queue.
Commit `ea2c7bb` limits the explicit null to links or activities with a server base at `android/app/src/main/java/com/danhaywood/timesheetapp/PendingStorage.kt:190`.
The regression case at `android/app/src/androidTest/java/com/danhaywood/timesheetapp/ProjectStorageTest.kt:104` adds an unrelated mapped day and asserts that the inverse cancels the legacy operation.

## Pre-existing defects

No findings.

## Verification and open questions

I checked OpenSpec status, the proposal and deltas, current shared weekly requirements, the archived pending edit design, the implementation diff and related editor, Room and replay paths.
`git diff --check 859171a ea2c7bb` passed.
I reviewed tests statically and left build and device verification to the implementing agent.
The interactive midnight and zone change scenario remains unverified.
