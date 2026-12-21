# Review of track-pending-edits

Baseline `f1b1fed` precedes proposal `8218d32`.
Reviewed through `13d0451`, including the Room schema, store, lifecycle, Compose feedback, tests and manual checks.
The working tree was clean at review start.

## Regressions introduced by this change

No regressions found in existing behaviour.

## Pre-existing defects

No findings.

## Verification and open questions

### P2 Keep an unsent tagged save together through Redo

At `android/app/src/main/java/com/danhaywood/timesheetapp/PendingEdit.kt:14-17`, Undo of an entry created with a new ticket drops the entry target from the queued operation.
The ticket survives as required by `openspec/changes/archive/2026-12-20-tag-activities-with-tickets/design.md:47-48`.
Immediate Redo supplies only the entry and links, so the subset check rejects it and the store appends a second operation.
The count rises to two and simulated delivery can acknowledge the ticket separately despite restoring the original single unsent save.
This is a new pending-work gap against `contract/README.md:77`.
The baseline restored the entry and retained the ticket without a queue.
Retain enough information to recognise that exact reversal while the tail is unsent.
Extend `android/app/src/androidTest/java/com/danhaywood/timesheetapp/PendingStorageTest.kt:108-112` through Redo and check that one operation again contains both records.

### Checks

Ran `git diff --check f1b1fed..13d0451` and `openspec validate track-pending-edits --strict` successfully.
Traced the queue and history paths statically against the sync contract.
The implementing agent is running Android checks separately.
I did not run device tests or verify TalkBack manually.
