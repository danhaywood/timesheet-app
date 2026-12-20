# Activity 11 review — refine-android-editor

The proposal baseline is `3b0320b` above `a2db174`.
The review covered `f17599c`, the palette change and local editor, sample, test, guide, task and manual pack changes.
The final palette commit `398c0c4` includes a subsequent padding adjustment for DP-CM-PFMAIN.
The editor and sample changes in `51c3c28` include a subsequent accessibility label and a line-by-line text measurement check.

## Regressions introduced by this change

No open regressions remain.

### Resolved P2 — Make the new project field focusable

The original project chips accepted keyboard focus.
At `android/app/src/main/java/com/danhaywood/timesheetapp/AllocationEditor.kt:83–89`, the initial replacement Row used a menu anchor with no focus target.
Material 3 version 1.4.0 supplies a focus requester and key handling through the anchor but depends on its underlying field for focusability.
Tab could skip the field, leaving the software keyboard dismissal without the intended project focus.
The revised field adds a focusable modifier after the anchor when choices exist.
The regression check at `android/app/src/androidTest/java/com/danhaywood/timesheetapp/AllocationEditorTest.kt:55–56` verifies the focus action.

### Resolved P2 — Send Back to the focused project menu

The initial test called Espresso Back while the popup owned focus.
The implementation run recorded a RootViewWithoutFocusException before testing dismissal.
The revised `android/app/src/androidTest/java/com/danhaywood/timesheetapp/AllocationEditorTest.kt:57–59` sends a Back key to the focused window and verifies dismissal and draft retention.

## Pre-existing defects

No open pre-existing defects were identified in the reviewed paths.

### Resolved P2 — Retain the isolated sample during configuration changes

At the proposal baseline, `android/app/src/main/java/com/danhaywood/timesheetapp/MainActivity.kt:71–75` used composition-local memory for the debug sample.
Rotating while editing that sample recreated the initial day and lost the draft and Undo history.
This would also lose Redo history during the new sample trial.
The updated activity at lines 34–40 and 78–80 retains the day in a separate activity-scoped model without opening Room.
The recreation test at `android/app/src/androidTest/java/com/danhaywood/timesheetapp/MainActivityTest.kt:44–65` covers a pending draft and an available Redo step.

## Verification and open questions

Strict validation of the change and `git diff --check 3b0320b` passed.
Source review traced both history stacks through save, retry, acknowledgement recovery, refresh, catalogue changes, date navigation and reporting.
The review also covered palette gesture handling, repeated slot and endpoint taps, editor selection, inactive assignments and the migrated tests.
Device runs belong to the implementation checks.
Spoken announcements and physical Pixel measurements were outside this source review.
