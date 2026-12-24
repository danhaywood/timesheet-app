# PostgreSQL acceptance checks

Use a disposable deployment and test phone data only.
The examples use the [reviewed fixture](reference-data.md) and the 24 December 2026 PostgreSQL 16 rehearsal, independent of the current date.
For mobile tests open `android/` in Android Studio with an API 37 test emulator or use a dedicated test Pixel.
Start commands at the repository root with Java 21, Maven, Python 3 and Docker.
The [runbook](../../../../backend/runbook-backend-deploy.md) supplies Ubuntu provisioning, service commands, the step 6 database queries and the step 9 mobile request.
Run each scenario on a fresh copy of the specified initial state.
Keep the operator as the only user until recovery has been proved.

## MT-1 Independent migrations and unchanged H2 demo

**Given** a clean checkout and no database overrides, use the [backend checks](../../../../backend/README.md#backend-schema-migrations).

**When** running the editor build, JAR verifier and Python tests, inspect the packaged paths with `jar tf backend/webapp/target/*-exec.jar | grep db/migration`.

**Then** expect H2 versions `20261224_0657` and `20261224_0735` and PostgreSQL `20261224_0743` in separate directories.
Malformed dates, duplicate versions, missing engines, edits and older additions fail verification.
The H2 demo still creates three sample working days and the H2 restart checks preserve their own history.

Result:

## MT-2 Production startup and first reference fixture

**Given** an empty PostgreSQL 16 database prepared using steps 1–5, start the packaged service.

**When** running step 6, inspect the service log and open Wicket with the saved operator password.

**Then** Flyway finishes before fixture creation and requests cannot access partially seeded records.
Check every owner, binding, increment, recording rule, client and project against the fixture.
Check seven periods per invoiced client including 1–28 February 2027 and the whole of December 2026.
HAL and Home have none.
There are no activities, days, tickets or receipts.
Port 5432 is loopback-only and the external port 8080 probes fail.

Result:

## MT-3 Unsafe startup and atomic retry

**Given** Docker with no connection to the mini, run `bash backend/deploy/tests/postgresql.sh`.

**When** the production tests reject missing credentials, an H2 override, unreachable PostgreSQL, unmanaged tables, incompatible history, failed SQL and unmarked receipts, inspect the refusal messages.
The test forces failure during May creation and launches two concurrent retries.

**Then** each unsafe start exits without serving business data or falling back to H2.
Rollback leaves no marker or business rows.
The retries agree on Dan’s UUID and leave one marker and 14 periods.

Result:

## MT-4 Switch either disposable H2 installation

**Given** a test mini with either the legacy or Flyway H2 service and unrelated files in its state folder, record the origin and Wicket password.
Use a separate test installation for each starting version.

**When** following step 5, first try a nonempty destination, then an empty destination with cancellation, then confirm the exact hostname and path with the empty destination.

**Then** both refusals leave the old file intact.
Confirmation removes only `bookings.mv.db` while stopped.
The PostgreSQL deployment keeps the HTTPS route and password and contains no previous bookings.
Check that an empty systemd drop-in directory is accepted and an active rehearsal override blocks the switch.
The automated boundary checks run in `bash backend/deploy/tests/upgrade.sh`.

Result:

## MT-5 Private access and unchanged Android isolation

**Given** a fresh rehearsal with Dan’s assigned login, use the MacBook and Pixel on the approved tailnet.
For the mismatch case use a test phone store with a local server reference to a different owner UUID from Dan’s step 6 UUID.

**When** recording Dan’s `Mini rehearsal` and Seb’s `Seb only` entries for 14 December 2026 in step 8, run the step 9 checks.
Disconnect the previous Android connection and reconnect to the same private origin.
Repeat separately with the mismatched reference.

**Then** Dan sees seven days and his hour with `WI#001` and no Seb entry.
After a rename use the recorded UUID in step 7 and confirm a different UUID fails.
Clearing his binding denies access across restart.
The mismatched connection must fail without relabelling work or removing local edits.
Verify the private URL is unreachable off the tailnet.

Result:

## MT-6 Populated upgrade and matching recovery

**Given** the disposable database produced by `bash backend/deploy/tests/postgresql.sh`, observe the accepted TDA1 save for 4 January 2027 and a conflicting request.

**When** the test changes a period, removes another, retires a project, dumps the database, migrates and separately restores, check both replay messages.
For the systemd equivalent follow steps 10–11 with a saved rehearsal week and its original request.

**Then** the prior and restored weeks match on identity, revisions, origin, time, duration and long ticket list.
Both receipts replay unchanged, a new activity gets a distinct ID and the failed database remains separate.
There are 13 periods including the amended label, and DOMESTIC remains inactive.
These checks also preserve existing editor and import behaviour.

Result:

## MT-7 Failed activation and invalid recovery

**Given** the isolated PostgreSQL instance and simulated systemd commands in `bash backend/deploy/tests/upgrade.sh`, run that script.

**When** the checksum fails before switching, startup fails after switching or readiness times out, inspect the reported outcomes.
The script also attempts restore with damaged data.

**Then** invalid backups prevent switching, failed candidates leave the service stopped and the prior JAR never opens a possibly migrated store.
Recovery selects the matching JAR and a separate store with the original receipt.
A corrupt dump is rejected.

Result:
