# Activity 8a review — manage-clients

Reviewed the Android changes from proposal baseline `4a87048` through `e8ac612`, including `d4df8af`, the exported Room schema, tests, checklist edits and the five manual scenarios.
The preceding archive is `21a5922`.

## Regressions introduced by this change

No findings.
The migration in `android/app/src/main/java/com/danhaywood/timesheetapp/ClientStorage.kt:18–43` retains project IDs, resolves equivalent labels in catalogue order and leaves blank assignments pending.
The monthly query in `android/app/src/main/java/com/danhaywood/timesheetapp/TimesheetDatabase.kt:30–37` retains unresolved and excluded work for By project.
Filtering and grouping by client identity take place in `android/app/src/main/java/com/danhaywood/timesheetapp/MonthlyTotals.kt:26–39`.

## Pre-existing defects

No findings in the reviewed paths.

## Verification and open questions

Strict OpenSpec validation for manage-clients and `git diff --check 4a87048..e8ac612` passed.
Traced client creation, project cancellation, save reconciliation, restricted deletion and monthly reporting against the previous specifications and the Activity 8a scenarios.
The revised search in `android/app/src/androidTest/java/com/danhaywood/timesheetapp/ClientDirectoryTest.kt:82–102` uses a substring so the text field cannot match the intended Domestic row.
No unmet application requirements identified by inspection.
The manual pack now specifies the initial assignments in MT-3 and the Home rename in MT-4.
The implementation session reported 27 passing unit tests and 43 passing emulator tests on API 37.
This review did not independently execute device tests or inspect the user’s Pixel database.

## Starter catalogue follow-up for manage-clients

Reviewed the working tree against `98f245c`, including the untracked Room schema 5 and starter catalogue, the Android tests and updated Activity 8a artifacts.

### Regressions introduced by this change

No application regressions found.
The fresh installation callback and upgrade share the catalogue in `android/app/src/main/java/com/danhaywood/timesheetapp/StarterCatalogue.kt:8–26`.
The upgrade checks original identities and customisations before removing unused projects and preserves referenced projects as inactive at lines 28–36.
Lines 39–66 reuse existing normalised names and retain assigned clients and reporting preferences.

### Pre-existing defects

No findings in the reviewed paths.

### Verification and open questions

Strict validation of manage-clients and the Git whitespace check passed.
Room schemas 4 and 5 differ only by version.
The mixed-label test at `android/app/src/androidTest/java/com/danhaywood/timesheetapp/ProjectStorageTest.kt:96–122` uses removable placeholders for blank and missing labels.
Using two custom names would exercise the requirement that retained, unmatched projects remain unresolved.
The monthly totals scenario for unassigned Domestic needs a custom unassigned example because the upgrade now links Domestic to Home.
I reviewed the test code and did not independently run the app or verify the Pixel.

### Follow-up verification

Both review gaps are resolved.
The mixed-label test now preserves Chores and Unassigned with unresolved client links, and the report scenario places Domestic under excluded Home.
The implementation session passed 27 unit tests and 44 emulator tests and reran all seven storage tests successfully after extending the mixed-label check.

## Client example review for manage-clients

Reviewed `206e353..b1e0ddc` including MT-7, excluding the separate activity archiving roadmap.

### Regressions introduced by this change

No application regressions found.
`android/app/src/main/java/com/danhaywood/timesheetapp/MainActivity.kt:35–73` gates the client example on both debug sample mode and the clients flag.
`android/app/src/main/java/com/danhaywood/timesheetapp/SampleDay.kt:20–43` creates an in-memory timeline without a working store.

**P3 — Link MT-7 to the two-flag launch.**
At `openspec/changes/archive/2026-12-20-manage-clients/manual-tests.md:111`, point to the normal offline section at `docs/android-agent-workflow.md:138` so testers reach the client example command directly.

### Pre-existing defects

**P3 — Update the normal offline instructions.**
The six-project expectation and Alpha/Beta steps in `docs/android-agent-workflow.md:149–173` predate this example and need the thirteen-project catalogue with TDA1/TDA2.

**P3 — Check Domestic before filtering.**
At `openspec/changes/archive/2026-12-20-manage-clients/manual-tests.md:53`, the Needs client filter hides Domestic once linked to Home.

### Verification and open questions

I confirmed both earlier mixed-label and reporting corrections.
Strict change validation and the revision whitespace check passed.
The implementation session is running the Android suite separately.

### Resolution

All three documentation findings are resolved.
MT-7 now links to the two-flag command, normal offline checks use the thirteen-project catalogue and MT-3 checks Domestic before filtering.
The implementation session passed 45 emulator tests including the client example launch.
