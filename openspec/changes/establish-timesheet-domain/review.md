# Independent review of establish-timesheet-domain

The baseline is `9718b03`, parent of proposal `47fd585`.
I reviewed through `2a0482a` and rechecked the local corrections to RecordBase, Project and CatalogueTest before the implementation commits were consolidated.

## Regressions introduced by this change

None outstanding.
The baseline had name-only projects and no client catalogue, ticket allocation or day aggregate.

## Pre-existing defects

None found in the reviewed scope.

## Verification and open questions

### P2 · Normalise non-breaking spaces before checking names · Resolved

At `backend/module-timesheet/src/main/java/com/danhaywood/timesheetapp/RecordBase.java:20–32`, stripping before Unicode whitespace replacement left a leading space in the normalised key for a pasted non-breaking space followed by DSP.
This allowed a duplicate client and could turn a blank name into a stored space.
The correction trims Unicode whitespace before testing for blank input and collapsing interior whitespace.
I checked the new cases at `backend/module-timesheet-tests/src/test/java/com/danhaywood/timesheetapp/CatalogueTest.java:7–11`.

### P3 · Check formatted aliases against the storage limit · Resolved

At `backend/module-timesheet/src/main/java/com/danhaywood/timesheetapp/Project.java:50–63`, ten distinct 99-character aliases separated by commas fitted the input limit but expanded to 1,008 characters for a 1,000-character column.
The correction checks the formatted value before changing any property.
The regression case at `backend/module-timesheet-tests/src/test/java/com/danhaywood/timesheetapp/CatalogueTest.java:13–22` checks rejection without partial mutation.

### Checks and limits

Strict change validation and `git diff --check 9718b03` passed.
I inspected the eleven passing pre-correction Surefire results and traced project ownership, overlapping writes, boundary and ticket changes, precision and deferred readiness against the proposal and delta scenarios.
I reviewed the two additional tests in source and left Maven execution to the primary agent.
I did not independently run the IntelliJ launcher or the Wicket form sequences.
Android still permits reassignment under `openspec/specs/project-management/spec.md:9`, which the proposal explicitly defers to integration work.
No outstanding backend requirement gaps were found.

### Implementation verification

After consolidation at `ab992ae`, the implementation team verified both regression tests alongside the eleven existing checks with a clean Maven build.
The manual scenarios were reviewed and remain applicable.
