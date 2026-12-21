# Review of introduce-invoicing-periods

I compared proposal commit `6b460d2` with `c4c3348`, including the period model, demo fixtures, Seb import, tests and manual pack.
The worktree was clean at the final check and included the Import Seb mixin in `09a09d3`.

## Regressions introduced by this change

No regressions found.
The baseline accepted Seb's rows without a period.
The new date filter deliberately excludes work outside the selected DSP period before ticket creation and conflict decisions.

## Pre-existing defects

No pre-existing defects identified in the paths reviewed.

## Verification and open questions

I traced client-specific overlap checks, inclusive date boundaries, derived working days, excluded rows, session ownership and confirmation against the proposal and test cases.
The final revision directs the operator to reopen Import Seb after a period change in `backend/webapp/src/main/java/com/danhaywood/timesheetapp/SebImport.java:197`.
This resolves the earlier concern that retrying Preview with the same stale period would fail repeatedly.
I found no outstanding requirement gaps.
`git diff --check 6b460d2 c4c3348` passed.
I reviewed the automated tests and manual scenarios without independently running Maven or the browser.
Concurrent submissions and cross-session behaviour remain unverified by this review.

## Follow-up review of working days and Wicket titles

I compared `32a1f95` with `0f54fe5` in a clean worktree.

### Regressions introduced by this change

No regressions found.
The new query groups the client's matching activities by working day without joining ticket allocations.
The existing flat Activities query and Import Seb action remain in place.

### Pre-existing defects

No pre-existing defects identified in these paths.

### Verification and open questions

I reviewed the delta specification, MT-9, the integration test and the Causeway 4.0.0-M2 FullCalendar event handler.
The handler bookmarks the underlying day returned by `backend/webapp/src/main/java/com/danhaywood/timesheetapp/TimesheetApplication.java:68`.
`git diff --check 32a1f95 0f54fe5` passed.
I did not independently run Maven or exercise the browser.
The title setting in `backend/webapp/src/main/resources/application.properties:12` applies across Wicket, so a browser check of an unrelated table would also be useful.
I did not verify how Wicket handles a saved summary bookmark after an amendment excludes the day.
In that case `backend/module-timesheet/src/main/java/com/danhaywood/timesheetapp/InvoicingPeriods.java:86` calls `getFirst()` on an empty result, although normal calendar navigation uses the working day bookmark directly.

## Navigation review

I compared `f35ca78` with `514f93d` for period and client navigation only.
There were no local edits in scope.

### Regressions introduced by this change

No regressions found.
The six new actions select existing records without changing the period or its activities.

### Pre-existing defects

No pre-existing defects found in the navigation paths.

### Verification and open questions

I checked the layout, MT-12 and the integration tests against the navigation requirements.
I traced chronological direction, disabled endpoints, client ordering, skipped clients and the earlier-period tie break.
`git diff --check f35ca78 514f93d` passed.
I found no outstanding navigation requirement gaps and did not independently run Maven or Chrome.

## Working Day links to invoicing periods

I compared `764bba0` with `d6d0948` for the Working Day links only.
There were no local edits in scope.

### Regressions introduced by this change

No regressions found.
Working days now link to matching periods without changing day ownership or storing new associations.

### Pre-existing defects

No pre-existing defects identified in the paths reviewed.

### Verification and open questions

I checked the revised specification, layout, integration test and MT-14 against the client and date query.
The test covers both inclusive boundaries, repeated activities, multiple clients, amendments and removal of the last matching activity.
`git diff --check 764bba0 d6d0948` passed.
I found no unresolved requirement gaps and did not independently run Maven or Chrome.

## Final review before archive

I checked the implementation from `6b460d2` through `6089fbb`, focusing on the remaining menu, layout, import link and editor changes.
There were no local edits in scope.

### Regressions introduced by this change

No regressions found.
The import link checks session ownership before resolving the period.
The revised summary bookmark lookup now returns zero activities when an amendment excludes the day, resolving the earlier concern.

### Pre-existing defects

#### P3 — Clarify the editor's root deployment requirement

At both revisions, `web/src/wasmJsMain/kotlin/Editor.kt:30` recognises only paths beginning with `/timesheet/`.
Opening `/app/timesheet/index.html?date=2026-12-01` therefore selects the preview in `web/src/wasmJsMain/kotlin/Main.kt:39` and ignores the period date.
The new test at `backend/webapp-tests/src/test/java/com/danhaywood/timesheetapp/EditorTest.java:279` checks URL construction under `/app` only.
Document the root deployment requirement explicitly or test a prefixed deployment with context-aware editor detection, GraphQL and Wicket URLs.
The documented root deployment is unaffected.

### Verification and open questions

I checked the grouped menus, period tabs and header, session-bound return link, date selection and editor tests against the revised manual scenarios.
Dan's Timesheet retains the usual owner selection, which defaults to Dan in the demo.
`git diff --check 6b460d2 6089fbb` passed.
I did not independently run builds or browser checks.
