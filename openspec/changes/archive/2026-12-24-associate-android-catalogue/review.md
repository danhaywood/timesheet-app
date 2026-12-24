# Independent review of associate-android-catalogue

The baseline is proposal commit `a7cf28b`.
The final review covers implementation through `1c5be6d`, including the UI tests and local task checklist.

## Regressions introduced by this change

Both P2 findings are resolved.
No outstanding findings remain.

### P2 Preserve recovery decisions when deletion history changes — resolved

The previous weekly refresh had no deletion history or restore identity.
The initial implementation threw before evaluating dataset continuity if a backup or replacement lacked an earlier marker.
In `e35e71b`, `android/app/src/main/java/com/danhaywood/timesheetapp/AssociationStorage.kt:78–82` passes the previous markers into the comparison.
`android/app/src/main/java/com/danhaywood/timesheetapp/AssociationPlan.kt:24–25` and lines 50–51 now expose history mismatches to the shared decision, preserving reconnection priority for a changed dataset.
`android/app/src/androidTest/java/com/danhaywood/timesheetapp/AssociationStorageTest.kt:106–122` covers replacement, restoration and missing history while retaining local state.

### P2 Explain owner changes during catalogue reads — resolved

The earlier weekly request used a single invalid-week message.
The initial association implementation reused that message when a valid catalogue identified another owner.
In `b1daf50`, `android/app/src/main/java/com/danhaywood/timesheetapp/CatalogueDownload.kt:29` rejects the reply before mapping it and returns a dedicated failure.
`android/app/src/main/java/com/danhaywood/timesheetapp/MobileRead.kt:35` directs the user to reconnect and review without revealing the unexpected identity.
`android/app/src/test/java/com/danhaywood/timesheetapp/CatalogueDownloadTest.kt:31–36` checks the failure classification.

## Pre-existing defects

No independent pre-existing defects identified.

## Verification and open questions

Static review traced fresh setup, upgrade, comparison, confirmation and refresh against the existing bootstrap, refresh and shared catalogue contracts.
I rechecked both fixes and their regression tests and ran `git diff --check a7cf28b` successfully.
I did not run builds, tests, network requests or device checks.
The manual testing pack was absent at this checkpoint.
