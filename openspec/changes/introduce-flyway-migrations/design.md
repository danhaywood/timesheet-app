## Context

The [proposal](proposal.md) follows the [fixture reset](../archive/2026-12-23-simplify-timesheet-identity/design.md) and the [weekly editor](../archive/2026-12-21-introduce-causeway-backend/design.md).
Today the webapp disables Flyway and asks EclipseLink to create tables.
Both H2 profiles use `DATABASE_TO_UPPER=false`.
Production uses `/var/lib/timesheet/bookings.mv.db` and the mini already has rehearsal data.
The [upgrade script](../../../backend/deploy/upgrade.sh) assumes both releases can open the same database.

## Goals / Non-Goals

Give one component responsibility for schema changes and prove that an upgraded store preserves the saved week and operation receipts.
Keep the current H2 path, domain model, Tailscale policy and deployment layout.
Exclude conversion of legacy rehearsal data, PostgreSQL, Android Room, new APIs, scheduled backups and automated downgrade SQL.

## Decisions

### Start Flyway on the application datasource

Use the Spring Boot 4 managed Flyway starter in `backend/webapp` and package SQL under `src/main/resources/db/migration`.
Use the existing datasource so the migrated schema, case rules and credentials match those used by EclipseLink.
Remove the Flyway opt-out and explicitly disable EclipseLink DDL in all profiles.
Prove initialization order against Causeway’s actual entity manager factory, adding a Spring database initialization dependency there only if required.
The same packaged migrations run before JPA and before demo fixtures on every startup.
A separate migration CLI would require operators to keep its credentials, SQL and release aligned.

### Review the initial schema once

Capture the current release’s generated metadata from a disposable H2 store before disabling DDL.
Review the SQL against all mapped entities, including EditorReceipt, any framework tables and the actual generator objects and seed values used by RecordBase.
Compare column names and case, types, precision, defaults, nullability, keys, relationships, constraints and indexes.
Exercise new inserts after restarting a populated store to catch ID collisions.
Keep demo rows in the existing demo fixture runner and production business tables empty.
Reject automatic baseline adoption because an unmanaged schema gives no evidence that it matches this SQL.

### Make the migration sequence reproducible

Use `Vyyyymmdd_hhMM__xxxx.sql`, for example `V20261224_1435__create_timesheet_schema.sql`.
Use UTC calendar date and 24-hour hours and minutes to avoid repeated local times during clock changes.
Choose a unique later minute for each new migration and resolve collisions before release.
Check real dates, valid times, descriptions, unique versions and append-only ordering against the prior release in verification.
Enable Flyway naming and checksum validation, reject missing or newer applied migrations and disallow out-of-order execution, automatic baselining and clean.
Never repair history on startup.
Test a later additive migration from a test-only location alongside the production scripts so the deployed schema needs no artificial second change.

### Stop on unsafe upgrades

Keep the existing maintenance lock and verified cold snapshot of database, release, service unit and environment.
A backup failure before switching leaves the old release with its unchanged database.
Once a new JAR may have started, assume even a failed migration could have changed the schema.
Replace the previous automatic JAR rollback on this path with an explicit service stop, including cancellation of systemd retries, a nonzero exit and the snapshot path.
Disarm the backup helper’s restart trap before switching.
Keep the failed database for inspection and use the runbook’s full recovery procedure with the matching snapshot.
This trades automatic availability for a recoverable state without silently discarding later edits.

## Risks / Trade-offs

- A successful SQL migration alone cannot prove mapping compatibility.
  Run the full backend suite and compare persisted identities, revisions, durations, ticket membership, login bindings and replay results.
- A missing database file could look like a fresh install.
  Keep the existing nonempty file check on ordinary upgrades and require a deliberate first installation or fixture reset.
- An old deployment script can pull a new release during execution.
  Verify the privileged activation path enforces recovery safety even when invoked by the previous launcher.

## Migration Plan

1. On a new installation start the staged release on an empty store and verify history before creating owners.
2. On the rehearsal mini confirm all existing data is disposable, restrict access, stage the new release and verify a cold backup of the old one.
   If any data must be kept, stop and plan its conversion separately.
   Use the guarded reset to move the fixture database aside, keep the service stopped and select the staged JAR before starting.
   Use a dedicated first-switch procedure because ordinary upgrade requires a running service and an existing database.
3. Verify the initial history entry, restart, recreate owners and bindings and check the private week.
   Use normal backed-up upgrades for subsequent migrations.
4. On a disposable instance rehearse restoring a verified snapshot, its JAR, unit and settings with the matching separately held credential.
   Recheck bindings under restricted access and verify the saved week and original receipt before reopening writes.
