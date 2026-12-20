# Review of navigate-and-summarise-days

The baseline is `b0cb27e`, the revised monthly proposal and verified parent of the first implementation commit.
The review covers the Activity 8 implementation since that baseline, including tracked and untracked changes to storage, reporting, project editing and tests.

## Regressions introduced by this change

No open regressions remain.

### Resolved P2 — Keep aliases visible alongside client names

See `android/app/src/main/java/com/danhaywood/timesheetapp/ProjectsDialog.kt:91-98`.
The baseline rendered the aliases as a single supporting label.
When a project has both a client and aliases, the initial implementation emitted two sibling text nodes in the supporting slot.
Material 3 version 1.4.0 measures only the first supporting child in ListItem.kt at lines 264–265.
Searching for North on a project with alias North and client Acme therefore returned a row showing the client while hiding the matching alias.
The fix places the populated labels inside a single Column and omits the supporting slot when both fields are absent.
Rechecked `aliasSearchShowsBothAliasAndClient` in `android/app/src/androidTest/java/com/danhaywood/timesheetapp/ProjectManagerTest.kt:53-60`, which searches for “nor” and checks the visibility of both Acme and North.

## Pre-existing defects

No independent pre-existing defects identified.

## Verification and open questions

Inspected the revised proposal, design, delta specs, tasks, synced project requirements and archived project design.
Reviewed the migration, report query and aggregation, working timeline guards, project editing and related unit and instrumentation tests.
Checked the installed Material 3 source and ran `git diff --check b0cb27e` successfully.
This was a static review without builds or device checks.
Reviewed the five manual scenarios, including the alias retention check in MT-1.
