# Review of default-client-ticket-prefix

Reviewed proposal `6242f34` and implementation against baseline `c7eecbd`.
Rechecked the amended web and Android changes through `18cc75a`, including the task list and manual scenarios MT-7 and MT-8.

## Regressions introduced by this change

No open findings.

### Resolved P2 Keep staged ticket numbers intact during weekly conflict refresh

The initial implementation reinterpreted an already staged number after a client prefix change.
Unlike the baseline, it could change 001 to WI#001 or silently lose a 253-digit ticket after expansion.
Commit `9c22f2c` at `web/src/commonMain/kotlin/ConnectedWeek.kt:84–94,115–118,157–159` now refreshes staged values directly and requires explicit correction before saving if their meaning has changed.
The regression test at `web/src/commonTest/kotlin/ConnectedWeekTest.kt:83–94` checks both lengths.

### Resolved P2 Preserve pending client cancellation across the Android upgrade

The initial migration left waiting client snapshots without ticketPrefix, breaking the baseline cancellation of unsent creation followed by deletion.
Commit `26637be` at `android/app/src/main/java/com/danhaywood/timesheetapp/ClientStorage.kt:27–48` upgrades both sides of waiting client edits using the migrated DSP identity and leaves frozen payloads untouched.
The regression test at `android/app/src/androidTest/java/com/danhaywood/timesheetapp/ProjectStorageTest.kt:92–104` checks that removing an unused client created under version 9 leaves zero pending operations.

## Pre-existing defects

No findings.

## Verification and open questions

Strict change validation and `git diff --check c7eecbd..18cc75a` passed.
Traced catalogue, ticket, import, pending-edit and refresh paths statically.
I reviewed the regression tests and manual scenarios without running the builds or UI checks, which the implementing agent handles separately.
