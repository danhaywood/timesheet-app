# Independent review of align-android-catalogue

The baseline is proposal commit `6b91753`, whose parent is `c7dcaad`.
I reviewed implementation `c47d5d6` and the local follow-up edits to project validation, ticket search, timeline imports, tests and the project-management delta.

## Regressions introduced by this change

No open findings.

### P2 · Preserve the original ticket title query (resolved)

At `android/app/src/main/java/com/danhaywood/timesheetapp/TicketField.kt:97-100`, the initial implementation converted the query to a ticket number before searching titles.
Searching for `straße` used to find PF-123 titled “Estimate Straße”, but the transformed query became `STRASSE` and no longer matched.
The follow-up passes the original query to the saved catalogue and the trimmed query to staged title matching, keeping uppercase conversion for numbers.
The regression case is in `android/app/src/androidTest/java/com/danhaywood/timesheetapp/TicketEditorTest.kt:97-108`.

### P2 · Permit code edits with unchanged legacy aliases (resolved)

At `android/app/src/main/java/com/danhaywood/timesheetapp/Projects.kt:25`, the initial exemption required an unchanged code as well as unchanged aliases.
Renaming a project with an existing 101-character alias would fail after upgrade despite succeeding before.
The follow-up allows unchanged aliases on rename while checking for a collision with the new code.
The regression test is `preserveLegacyAliasesWhenRenamingWithoutIntroducingAConflict` in `android/app/src/test/java/com/danhaywood/timesheetapp/ProjectsTest.kt`.

## Pre-existing defects

No findings in the reviewed scope.

## Verification and open questions

I compared the Android changes with the proposal, delta requirements and earlier ticket behaviour and traced the migration, ownership, ticket search and save paths.
I inspected the follow-up fixes and tests and ran `git diff --check 6b91753` successfully.
I did not independently run the builds, device tests or manual scenarios.
The manual pack was being prepared during review.
The isolated sample has ticket editing but no project manager, so the project write checks apply to the working catalogue and its shared validators.

## Pixel feedback follow-up

I compared the Android working tree, including the new `android/app/src/main/java/com/danhaywood/timesheetapp/CatalogueInput.kt:24-46`, with planning commit `c123ed8`.

### Regressions introduced by this change

No findings.

### Pre-existing defects

No additional findings in the affected UI paths.

### Verification and open questions

I traced uppercase display and cursor mapping, original-query title matching, field-specific errors, alias indexing, ticket conflict warnings and the form-level save failure paths.
I inspected the updated test cases without running them.
Physical keyboard behaviour, selection within an expanded character and warning visibility with the on-screen keyboard open remain unverified by this review.
