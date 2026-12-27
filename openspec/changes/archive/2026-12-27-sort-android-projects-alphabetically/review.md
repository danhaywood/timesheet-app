# Review of sort-android-projects-alphabetically

The baseline is `987a00b`, the verified parent of proposal `5a06d5f`.
The review covers implementation commits `ea93f61` and `36083cb` plus the working-tree task edits and manual test pack.

## Regressions introduced by this change

No regressions identified.
The change intentionally replaces insertion order for working display lists and retains catalogue positions in storage.
The original sample continues to use its supplied sequence.

## Pre-existing defects

No independent pre-existing defects identified.

## Verification and open questions

Static review covered the proposal, design, specification deltas, tasks, six manual scenarios, Android changes, existing palette and catalogue requirements and prior project gesture design.
I traced activity and client selection, palette gestures, private storage, refresh and the pending queue tests.
I did not run builds, tests, TalkBack or device checks.
Both original findings concern new requirements and are resolved in `36083cb`.
No outstanding findings remain.

### P2 Keep failed favourite writes visible after a fast dismissal — resolved

The original draft allowed immediate dismissal before the preference write finished, hiding a subsequent failure until Projects reopened.
At `android/app/src/main/java/com/danhaywood/timesheetapp/ProjectFavourites.kt:84-101` the saving flag covers the write through publication of success or failure.
At `android/app/src/main/java/com/danhaywood/timesheetapp/ProjectsDialog.kt:42-50,122` and `android/app/src/main/java/com/danhaywood/timesheetapp/WorkingTimeline.kt:193-195` the pending write now guards Done, navigation and Back.
The failure and retry scenario in `android/app/src/androidTest/java/com/danhaywood/timesheetapp/ProjectManagerTest.kt:64-84` checks the original order and successful recovery.
MT-6 records the remaining manual timing check.

### P2 Exercise the working favourite action with a queued edit — resolved

The initial test mutated an isolated preference store without involving the screen.
At `android/app/src/androidTest/java/com/danhaywood/timesheetapp/CatalogueSyncTest.kt:103-140` the revised test attaches a working screen to the same Room store, toggles the saved project and checks the dismissal guard and published order.
It compares the stored projects, pending operation and scheduling state before two exchanges and verifies one expected upload.
Both waits use suspending polling within the existing five-second timeout so the Room fixture can observe state changes without a Compose host.
The implementer reported that all 15 final offline checks passed.
