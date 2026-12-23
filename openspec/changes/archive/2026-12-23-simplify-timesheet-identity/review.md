# Independent review of simplify-timesheet-identity

Compared baseline `cb77377` with the proposal at `a7f52a5`, commits through `ded2656` and the local implementation, tests and new schema and fixture files.
The agreed release boundary is a disposable fixture reset with same-version persistence.

## Regressions introduced by this change

### P1 Preserve the revision of a ticket entered directly on Save — resolved

At baseline `web/src/commonMain/kotlin/ConnectedWeek.kt:212–220` staged the input before serialising the selected ticket revision.
The initial number-based implementation collected revisions before resolving the text field.
Entering an existing number and submitting directly could silently recreate a concurrently deleted ticket without its details.
A subsequent conflict refresh could also throw when looking up a selected ticket no longer in the catalogue.
Rechecked the local fix at `web/src/commonMain/kotlin/ConnectedWeek.kt:178–185`.
Both membership and revisions now use the final selection and missing dependencies produce a validation error handled by the editor.
The regression test at `web/src/commonTest/kotlin/ConnectedWeekTest.kt:58–65` checks direct shorthand entry and a missing selection.

## Pre-existing defects

No independent findings.

## Verification and open questions

### P1 Exercise overlapping attachment and deletion transactions — resolved

The original test committed attachment before attempting deletion and the old foreign key no longer protects number-based membership.
Rechecked the live path at `backend/module-timesheet/src/main/java/com/danhaywood/timesheetapp/WorkingDays.java:32–37` and `Activity.java:120–128`.
A new activity can use its day’s catalogue service to lock the selected ticket by UUID before attaching its number.
`Projects.java:17–36` rejects a deleted selection and takes the competing write lock before scanning for exact tokens.
Save and Seb import also lock existing ticket rows in their write transactions.
`backend/webapp-tests/src/test/java/com/danhaywood/timesheetapp/AdministrationTest.java:147–177` now exercises a competing write lock from a separate persistence context during attachment and rejects a stale selection after deletion.
The overlapping case checks the lock directly and the subsequent tests cover the deletion action and whole-token matching.

### P2 Allow selection of a code at creation — resolved

The initial creation forms always used the cleaned name as the code.
`android/app/src/main/java/com/danhaywood/timesheetapp/ProjectsDialog.kt:114–128` and `ClientDirectory.kt:74–90` now accept an explicit creation code and show saved codes read-only.
`backend/module-timesheet/src/main/java/com/danhaywood/timesheetapp/Projects.java:47–66,78–92` accepts and validates optional overrides.
`backend/webapp-tests/src/test/java/com/danhaywood/timesheetapp/AdministrationTest.java:136–145` checks distinct codes and labels through renaming.

No outstanding findings from this recheck.
Reviewed the change artifacts, initial manual checks, applicable synced specs, previous Web design and relevant source and test diffs.
Ran `git diff --check cb77377` successfully.
Verification was static and did not include independently running builds, concurrency tests, browser or emulator scenarios.
Documentation and manual checks were still being updated.
