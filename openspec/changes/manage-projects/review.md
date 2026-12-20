# Review of manage-projects

The baseline is `ebd0705`, the verified parent of proposal `ca47772` including the backend merge.
The review covers Android changes through `2af10e7`, tracked working tree changes and the untracked ProjectManager, ProjectsDialog and ProjectManagerTest files, plus the subsequent recovery fix and ProjectSaveTest.
Backend functionality is outside this change.

## Regressions introduced by this change

No open regressions remain.

### Resolved P2 — Reconcile project saves after a failed confirmation read

See `android/app/src/main/java/com/danhaywood/timesheetapp/WorkingTimeline.kt:72-114,203-214` and `android/app/src/main/java/com/danhaywood/timesheetapp/ProjectsDialog.kt:38-56`.

The baseline retained uncertain allocation writes for reconciliation on Retry.
The initial project path forgot the submitted value after a failed confirmation read, leaving an already committed creation open as a new draft and causing a false conflict on further editing.
The fix keeps the submission locked until Retry rereads the same UUID and reconciles the result.
A matching committed record closes the draft, while rollback leaves the draft available for correction or cancellation.
The regression cases in `android/app/src/test/java/com/danhaywood/timesheetapp/ProjectSaveTest.kt:10-55` cover both outcomes, guard against editing or dismissing the uncertain draft and assert that Retry issues no second write.

## Pre-existing defects

No independent pre-existing defects identified.

## Verification and open questions

Reviewed the proposal, design, delta requirements and tasks alongside the archived offline design and current storage and timeline specs.
Inspected migration, storage, project validation, Undo and Compose test paths.
No manual pack was present during the initial review.
Verified the proposal parent and ran `git diff --check ebd0705` successfully.
This was a static review without builds or device checks.
