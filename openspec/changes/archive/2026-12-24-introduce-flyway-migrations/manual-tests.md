# Flyway release checks

## Setup

Use a disposable checkout with JDK 21, Maven, Python 3 and Docker, with the [backend prerequisites](../../../../backend/README.md#backend-schema-migrations).
Run commands from the repository root.
Use the [runbook](../../../../backend/runbook-backend-deploy.md) on an isolated Ubuntu rehearsal host for service steps.
Never reset an active store or point test scripts at the deployed mini.
All examples use local H2 fixtures from 24 December 2026.
The packaged JAR, file recovery and simulated activation paths were exercised locally.
Live systemd, Wicket browser and Tailscale checks on the physical mini are *unverified*.

Build and launch a fresh test instance in a private directory.

```bash
mvn -B -f backend/pom.xml -Peditor clean verify
JAR=$(realpath backend/webapp/target/*-exec.jar)
STORE=$(mktemp -d)
start_fixture() {
    TIMESHEET_DATABASE="$STORE/bookings" TIMESHEET_PASSWORD=fixture-only \
        java -jar "$JAR" --spring.profiles.active=production --server.port=0 \
        --spring.datasource.username=sa --spring.datasource.password= "$@"
}
```

Stop with Ctrl+C and wait for shutdown before copying or inspecting the files.
Use an H2 2.4.240 SQL client on a **closed disposable copy** with `jdbc:h2:file:<absolute-directory>/bookings;DATABASE_TO_UPPER=false;IFEXISTS=TRUE`, user `sa` and empty password.
Use these queries to find the fixture records and compare results before and after each operation.

```sql
SELECT version, script, success FROM flyway_schema_history WHERE version IS NOT NULL ORDER BY installed_rank;
SELECT ID, UUID, tailscale_login FROM TIMESHEETOWNER ORDER BY ID;
SELECT d.work_date, a.UUID, a.VERSION, a.DURATIONSECONDS, a.TICKETNUMBERS
FROM ACTIVITY a JOIN WORKINGDAY d ON d.ID=a.DAY_ID ORDER BY d.work_date, a.ID;
SELECT RECEIPTKEY, RESPONSEBODY FROM EDITORRECEIPT ORDER BY RECEIPTKEY;
```

## MT-1 Fresh and repeated startup

Covers creation through Flyway and unchanged demo isolation.

**Given** an empty STORE, run `start_fixture` and stop it after startup.
**When** you repeat the command and inspect the closed database, compare both startup logs.
**Then** version 20261224.0657 runs once before JPA, the second startup reports an up-to-date schema and no production owners exist.
Run `mvn -B -f backend/pom.xml -Pdemo -Dtest=PackagedProfileTest -Dsurefire.failIfNoSpecifiedTests=false verify` and check the separate in-memory demo still has three owners.

Result:

## MT-2 Validate the release sequence

Covers ordered immutable history and the deployment checks.

**Given** the packaged JAR, run `python3 backend/deploy/check_migrations.py "$JAR" "$JAR"`.
**When** you run `PYTHONPATH=backend/deploy python3 -B -m unittest discover -s backend/deploy/tests -v`, inspect the generated test archives in the test source.
**Then** an unchanged release and a later 0658 migration pass.
An earlier or duplicate version, invalid calendar or time, missing description, changed SQL or removed file fails verification.

Result:

## MT-3 Refuse incompatible stores

Covers unsafe initialization and history validation.

**Given** separate disposable stores, use `mvn -B -f backend/pom.xml -Dtest=MigrationTest -Dsurefire.failIfNoSpecifiedTests=false verify`.
**When** the fixture opens unmanaged CLIENT tables with zero rows or ID 42, altered checksums, unavailable versions and broken SQL, inspect the logged startup failures.
**Then** each attempt fails before application readiness, legacy data survives and no baseline or repair is installed.
The test suite passes despite expected startup errors.

Result:

## MT-4 Upgrade, restart and replay

Covers business data preservation and unchanged receipt behaviour.

**Given** the EditorRestartTest fixture with owner Operator, login dan@example.org, project WORK, January 2027 period and ticket 001, run `mvn -B -f backend/pom.xml -Dtest=EditorRestartTest -Dsurefire.failIfNoSpecifiedTests=false verify`.
**When** the test applies the extra index migration, restarts, restores the cold copy and retries the original operation, compare the history in the logs.
**Then** the later migration runs once, the restored store has the original history and the same receipt returns with one 900-second booking on 1 January 2027.
The owner, ticket, period and revisions match and new tickets can still be inserted.

Result:

## MT-5 Failure during activation

Covers release activation and recovery safeguards.

**Given** Docker with the Maven Java 21 image, run `bash backend/deploy/tests/upgrade.sh`.
**When** the simulated upgrade encounters an older launcher, a checksum failure, a partial database change or a readiness timeout, inspect the outcomes.
**Then** the old launcher and invalid backup prevent switching.
Post-switch failures leave the service stopped and identify the original backup without reopening the changed database.
A retry while stopped reports the unhealthy release and exits with an error.
The final successful attempt keeps the new release running and a repeat check reports it already deployed.

Result:

## MT-6 First switch and full restore

Covers the operator recovery procedure and existing owner isolation.

**Given** a disposable pre-Flyway host with test fixtures, perform the [first switch](../../../../backend/runbook-backend-deploy.md#first-switch-to-flyway) and recreate Dan’s step 8 week and step 9 binding.
**When** you snapshot that store and upgrade to a later test release, try step 11 recovery with a copy of the snapshot whose SHA256SUMS has an incorrect digest.
Check that verification stops before extraction or service changes.
Repeat with the valid snapshot, retaining the failed store separately.
**Then** verify the matching JAR, settings, schema version, private login and single 3600-second DSP entry with WI#001.
Compare the saved operation receipt with the pre-upgrade copy before resuming writes.
The physical-host walkthrough is *unverified*.

Result:
