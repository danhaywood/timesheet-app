# 24c.7c recording rules rehearsal

## Setup

Use disposable stores and matching builds from this change.
The examples use synthetic fixtures, independent of the private server and Pixel.
All interactive expectations below are **unverified** unless a tester records a result.
Automated checks are listed separately.

- For Causeway and the connected weekly editor use JDK 21 in `backend/`, run `mvn -Pdemo,editor clean verify` and launch `TIMESHEET_PASSWORD=local-demo java -jar webapp/target/webapp-*-exec.jar`.
  Sign in through [Wicket](http://127.0.0.1:8080/wicket/) as `owner` with the demo password and open the [weekly editor](http://127.0.0.1:8080/timesheet/).
  Start a fresh demo for each scenario.
- For Android open `android/` in Android Studio and use the [API 37 Medium Phone](../../../../docs/android-agent-workflow.md).
  Run `./gradlew :app:assembleDebug :app:testDebugUnitTest` and install the debug build on the emulator.
  Use only the emulator for instrumentation.
- For contract fixtures run `mvn -B clean verify` from `contract/` and `web/gradlew -p shared jvmTest wasmJsNodeTest` from the root.
  For individual backend fixtures use `mvn -pl webapp-tests -am -Dtest=ClassName -Dsurefire.failIfNoSpecifiedTests=false test` in `backend/`, substituting the named class.
  Inspect the matching test assertions or pause at them in the IDE.
  Fixture-only replication exercises the domain without enabling mobile writes.

## MT-1 — Owner booking precision and persistent working days

**Given** demo owners Dan, Andi and Seb on the empty date 4 January 2027, select each in turn in the browser.
**When** you enter Dan 23:45–24:00, Andi 05:55–09:30 and Seb 1.50 hours, save each and refresh.
**Then** Dan retains 900 seconds on 4 January, Andi retains 215 minutes and Seb has no clock times.
Try a blank start for Dan and Andi, a 09:05 start for Dan and 1.25 hours for Seb.
Each invalid edit leaves the previous row unchanged.
Verify Wicket does not offer an ordinary policy change.

Result:

## MT-2 — Immutable creation origin and atomic day commands

**Given** the fixture in `AdministrationTest.retainsReplicatedClashAndProvenanceAcrossTransactions` for 9 June 2031, inspect the two transactions after the original save.
**When** the web corrects the 09:00 ANDROID booking to end at 09:30, compare the UUID and origin after reopening.
**Then** both original UUIDs and origins survive, the WEB entry remains at 09:30 and missing tickets still prevent reporting.
Use `EditorTest.writesThroughGeneratedViewerAndReplaysAfterCorrection` to verify a forged origin or null start fails and replay does not undo a later correction.

Result:

## MT-3 — Preserve clashes, atomic edits and exact totals

**Given** the synthetic Dan day in `WorkingDayTest` in `backend/module-timesheet-tests`, run the report, triple-clash and boundary cases independently in the IDE.
**When** the day contains 09:00–10:00 and 09:30–10:30, inspect the summary before and after reducing the clash.
**Then** expect 7200 booked seconds, 5400 distinct seconds and 1800 excess seconds.
An adjoining entry is unaffected.
Three coincident hours have 7200 excess seconds.
Reducing an overlap succeeds and moving it onto another booking fails without partially changing a boundary.

Result:

## MT-4 — Filtered reporting and deferred work item checks

**Given** `InvoicingPeriodTest` creates the Coverage period with one DSP booking overlapping ECP work, inspect the provisional DSP row.
**When** you check reporting status and attempt finalisation, then inspect the restored bookmark after narrowing the period, compare the visible totals.
**Then** the row initially shows one overlap and one ticket issue, includes only 3600 DSP seconds and prevents finalisation.
The stale bookmark has zero booked seconds.
In `WorkingDayTest.reportUsesWholeDayAndRechecksBeforeFinalising` verify unaffected work can finalise, the restricted counterpart is hidden and clearing the clash leaves the ticket check active until one ticket is attached.

Result:

## MT-5 — Authorised exchange, scoped reads and common validation

**Given** the [canonical Dan fixture](../../../../contract/src/test/resources/dan.json) and [approved documents](../../../../contract/graphql/README.md), run the contract checks and `PersistedWeekTest` and `MobileAccessTest`.
**When** you compare the generated responses with the canonical records, inspect the six absent dates, the 04:00 row and the final slot.
**Then** both queries preserve recordsTimes, origin, UUIDs, exact seconds and revisions.
Dan cannot see Seb's bookings.
A distinct intersecting interval is accepted and a duplicate UUID, invalid placement, unknown origin or missing policy rejects the entire week.

Result:

## MT-6 — Validated connected reads and Android mapping

**Given** the coincident and partially intersecting fixture tests in `ConnectedWeekTest` and `AndroidWeekTest`, run the web JVM tests and Android unit tests.
**When** you inspect the mapped activities, compare their keys and origins with the input.
**Then** both readers preserve both identities.
The web Save payload omits origin and Android preview leaves the local ledger unchanged.
Use `ConnectionDialogTest` on the emulator to open Server → More options → Off grid and inspect 04:00–04:45.
The server view remains read-only and switching back preserves existing edits.

Result:

## MT-7 — Durable local identity and local dates

**Given** the version 12 database in `ProjectStorageTest.version12KeepsLegacyNameWithoutReservingItsCode`, run the test on the emulator.
**When** Room opens through version 13 to 14 and reopens the saved project, inspect the booking, server reference and pending operation.
**Then** the 09:00–10:00 booking retains its ticket and 60 minutes, origin is ANDROID, owner policy is timed and the reference revision and queued payload survive.
On a fresh emulator capture a final quarter hour, undo, redo and reopen the day.
Verify that it stays on the original date with the same UUID and origin in Database Inspector.

Result:

## MT-8 — Imports and migration recovery

**Given** disposable H2 databases in `AndiImportTest`, `SebImportTest` and `EditorRestartTest`, run each fixture independently.
**When** you inspect imported bookings and the restart rehearsal using the [upgrade procedure](../../../../backend/README.md#upgrade-recording-rules-for-24c7c), check the rejected incomplete mapping before supplying verified values.
**Then** both import paths retain IMPORT, Andi's minutes and Seb's unplaced durations survive and an unmapped upgrade stops.
The mapped store reopens with a WEB booking, preserved receipt and timed policy.
Rollback restores the previous schema from the closed copy.

Result:

## Coverage

MT-1 through MT-4 cover domain policy, creation origin, atomic changes and both reporting requirements.
MT-5 and MT-6 cover the canonical exchange, exact weekly times, mobile scope, shared decoding, both connected readers and isolated server inspection.
MT-7 covers local storage and migration.
MT-8 covers existing importer behaviour and rollback.
MT-2, MT-5 and MT-7 also check existing replay, authorisation and offline editing guarantees.

## Automated verification

The Room upgrade in `4713bab` is covered by the Android migration checks.
The coordinated change in `16ea2f5` passed the following suites with synthetic data.

| Suite | Passed |
| --- | ---: |
| Contract | 21 |
| Backend domain and web application with editor | 110 |
| Viewer trial | 1 |
| Shared JVM and Wasm on Node | 17 and 15 |
| Web JVM | 13 |
| Android JVM | 72 |
| Android API 37 emulator | 90 |

The Android debug build, web development bundle and Wasm test compilation also succeeded.
Browser interaction, deployment and upgrades of the live stores remain unverified.
