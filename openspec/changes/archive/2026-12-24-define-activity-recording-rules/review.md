# Independent review of define-activity-recording-rules

I compared the uncommitted implementation against proposal `a76e0f4`, including the Android migration and schema, backend migration SQL, report model, shared validation, contract snapshots, browser and tests.

## Regressions introduced by this change

### P2 — Show the booking fields allowed by the owner policy

The baseline allowed a blank start and the first revision still offered that option to timed owners after validation began rejecting it.
Dan could follow the form guidance and see an error asking for decimal hours when the form required times.
Resolved on recheck.
`web/src/wasmJsMain/kotlin/Editor.kt:426-435` now shows start and end for timed owners and duration for other owners.
`web/src/commonMain/kotlin/ConnectedWeek.kt:195-197` checks placement before parsing the hidden amount.

### P3 — Exclude days outside a restored reporting period

The baseline restored a bookmarked summary with zero activities when the period no longer covered the date.
The first report predicate still counted that client's bookings and warnings after the dates changed.
Resolved on recheck.
`backend/module-timesheet/src/main/java/com/danhaywood/timesheetapp/PeriodWorkingDay.java:43-45` now checks both date and client.
`backend/webapp-tests/src/test/java/com/danhaywood/timesheetapp/InvoicingPeriodTest.java:268-270` checks both the restored count and booked seconds.

## Pre-existing defects

No findings in the reviewed paths.

## Verification and open questions

I ran `git diff --check a76e0f4` and `openspec validate define-activity-recording-rules --strict` successfully.
I traced overlap comparisons, boundary changes, filtered totals, provenance, migration checks and both weekly consumers.
I did not independently run builds, device tests or migration rehearsals.
The manual pack and migration documentation were still in progress at review time.
