# Client ticket prefix checks

## Setup

Use JDK 21 and run `mvn -Pdemo,editor clean verify` in `backend/`.
Run `TIMESHEET_PASSWORD=local-demo java -jar webapp/target/webapp-*-exec.jar` and sign in at [Wicket](http://127.0.0.1:8080/wicket/) as owner with local-demo.
Use the [weekly editor](http://127.0.0.1:8080/timesheet/) with the same session.
Start a fresh in-memory demo for each scenario.
Open `android/` in Android Studio with JDK 25 and launch the working debug app on a fresh Medium Phone API 37 emulator.
Use the seeded DSP, TDA1, TDA2 and ECP records from the 2026-12-21 demo.
Android remains offline and separate from the web demo.
Manual expectations are unverified except for the Causeway hint, switch and creation checked in MT-1.

## MT-1 Interactive entry in Causeway

**Given** the demo catalogue and Create Ticket under Clients, Projects & Tickets.

**When** selecting DSP, switching to ECP and returning to DSP to submit 001.

**Then** verify a read-only WI# reminder for DSP, no reminder for ECP and a saved DSP ticket WI#001.
Repeat with wi#001 and check the duplicate warning.

Result:

## MT-2 Client configuration

**Given** the DSP client in Causeway and an existing DEMO-101 ticket.

**When** using Change Ticket Prefix to set ab-, creating 002, clearing the setting and creating 003.

**Then** check AB-002 and 003 exist alongside unchanged DEMO-101.
Reopen DSP and check the prefix remains empty.

Result:

## MT-3 Interactive entry in the weekly editor

**Given** DSP ticket WI#001 created through Create Ticket and a new Dan activity on an empty date.

**When** choosing TDA1, entering 001, adding WI#001 again and then entering 002 before saving one hour.

**Then** check the WI# reminder and one link each to WI#001 and WI#002 after reopening.
Start another draft for an ECP project and check 001 remains bare with no hint.

Result:

## MT-4 Android entry and duplicate protection

**Given** an empty day and the starter catalogue.

**When** using Projects → TDA1 → Tickets to create 001 and then entering wi#001 in the TDA2 ticket directory.

**Then** check the hint appears for DSP, the stored number is WI#001 and a duplicate cannot be saved.
Open a TDA1 activity and use Add ticket to find 001.
Check the existing ticket is offered and saving attaches it once.
Confirm ordinary title searches still work.

Result:

## MT-5 Offline catalogue exchange

**Given** a new Android database with no pending work.

**When** clearing WI# in Projects → Clients → DSP, saving and restarting.

**Then** check the prefix is blank and one edit is pending.
In Android Studio Database Inspector run `SELECT original, replacement FROM pending_edits ORDER BY sequence` on timesheet.db.
Verify the client changed from WI# to an explicit null and a new DSP number 003 remains bare.

Result:

## MT-6 Historical numbers and migration

**Given** the version 9 database fixture in ProjectStorageTest with DSP ticket 001.

**When** running upgradeNineSeedsOnceAndQueuesExplicitClear on the emulator.

**Then** check the test passes with 001 preserved, WI# seeded once, zero queued migrations and one explicit clear.
For the backend, repeat the Seb import preview with a valid spreadsheet row whose ticket cell contains 001.
Confirm it remains 001.

Result:

## MT-7 Prefix changes while editing

**Given** a new weekly ECP activity with bare ticket 001 staged, with no such ticket already saved.

**When** setting ECP’s prefix to EC- in Wicket in a separate tab, submitting the draft and refreshing after the conflict.

**Then** verify 001 remains visible and saving requires explicit correction.
Remove the chip, enter 001 again and verify EC-001 is offered.

Result:

## MT-8 Preserve pre-upgrade Undo behaviour

**Given** the Acme client created offline under version 9 by the ProjectStorageTest fixture.

**When** running upgradePreservesCancellationOfAnUnsentClientCreation on the emulator.

**Then** check removing Acme cancels the unsent creation and leaves zero pending operations.

Result:
