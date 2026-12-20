# Review of persist-timesheet-locally

The baseline is `f470c81`, the parent of proposal `e7310a4`.
The review covers implementation through `73a9bc2` and the local Android UI, tests, workflow guide and task edits, including untracked `WorkingDayControls.kt` and `WorkingTimelineUiTest.kt`.

## Regressions introduced by this change

Both P2 findings were resolved in the local working tree.
No open regressions remain from this review.

### Resolved P2 — Guard an open editor against read failures

See `android/app/src/main/java/com/danhaywood/timesheetapp/DailyTimeline.kt:71` and `android/app/src/main/java/com/danhaywood/timesheetapp/AllocationEditor.kt:19-20,37-41,69-76`.

The baseline saved synchronously in memory.
The initial implementation let an editor close and lose its draft after a failed read on resume.
The revised editor checks whether the day is editable, blocks Save and Delete during failure and offers Retry inside the modal.
The regression test retains the draft through recovery and verifies that its description reaches the saved entry.

### Resolved P2 — Preserve the bottom viewport while a day loads

See `android/app/src/main/java/com/danhaywood/timesheetapp/DailyTimeline.kt:42-43,228-231`.

The baseline kept the bottom palette at least one row tall.
The initial empty loading state collapsed that row, allowing a larger viewport to clamp the scroll offset at 24:00.
The revised layout reserves 48 dp even when the palette is empty.
The regression test delays the next day’s records and compares the position of 24:00 before and after loading.

## Pre-existing defects

No independent pre-existing defects identified.

## Verification and open questions

Reviewed the active proposal, design, requirements and tasks against the synced timeline requirements, archived editing design and implementation.
Inspected the database and coordinator tests, activity tests and working timeline UI test.
Verified the proposal parent and ran `git diff --check f470c81` successfully.
This was a static review while the implementer ran builds and device checks separately.
Rechecked both local fixes against `android/app/src/androidTest/java/com/danhaywood/timesheetapp/WorkingTimelineUiTest.kt:64-106`.
The reviewer did not independently execute the new instrumentation test.
