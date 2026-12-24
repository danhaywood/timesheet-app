## Context

The [proposal](proposal.md) replaces the mini’s disposable file database before real use.
The [Flyway change](../2026-12-24-introduce-flyway-migrations/design.md) introduced a timestamped H2 schema, a JAR verifier and an upgrade path that requires a cold H2 snapshot.
The mini may still run the earlier EclipseLink release.
Both starting points lead directly to the same PostgreSQL installation.

## Goals / Non-Goals

Support one systemd service and one local PostgreSQL database on Ubuntu with a tested recovery path.
Keep the Web and Android contract, Tailscale Serve, Wicket password and local H2 development experience.
Exclude H2 data conversion, a dual-write period, database access from other machines, scheduled backups and rclone.

## Decisions

### Give production an explicit database

Install PostgreSQL and matching client tools from Ubuntu packages on the mini.
Document the tested major version and match it in integration tests.
Use a database and non-superuser login named `timesheet` with rights to migrate and use its own schema only.
Keep administrative operations with the local PostgreSQL administrator.
Bind TCP to loopback, restrict client authentication to local connections and verify no LAN or tailnet listener.
Supply the database password through a separate systemd credential alongside the existing Wicket credential.
Pass nonsecret connection settings through the service configuration.
Make both `prod` and `production` reject missing credentials, an unreachable database or a non-PostgreSQL datasource.
Verify the target database and schema agree across service startup, dump and restore procedures.
A failed connection must never lead to an empty H2 application.

### Keep independent Flyway histories

Package the PostgreSQL JDBC driver and Flyway database module alongside the development H2 dependencies.
Use explicit sibling migration locations and select exactly one for the datasource.
Keep the released H2 filename and contents intact when relocating it.
Use the existing UTC `Vyyyymmdd_hhMM__xxxx.sql` convention and compare migrations within each engine in the [JAR verifier](../../../../backend/deploy/check_migrations.py).
Reject a missing production history in a candidate JAR and changes to previously released scripts.
Use PostgreSQL’s native mappings and verify identifier case, generator allocation, uniqueness, foreign keys, date and time precision, optimistic locking and nullable logins.
Round-trip long ticket lists and both receipt bodies through EclipseLink, checking the current `@Lob` mappings with PostgreSQL.
Keep production integration tests on a disposable real PostgreSQL instance, with an explicit command that fails if unavailable.
Keep the fast H2 tests under a separate test configuration.

### Protect the first PostgreSQL release and subsequent upgrades

Replace H2-specific checks, reset instructions and backup paths in the [runbook](../../../../backend/runbook-backend-deploy.md), service and scripts together.
Use a one-time procedure for a fresh target with the old service stopped and writes paused.
Refuse to overwrite an existing PostgreSQL store.
Allow only the known disposable H2 files to be removed after confirming the host, path and stopped service.
No conversion, H2 backup, intermediate Flyway installation or automatic return to H2 is part of this procedure.
If the switch fails, keep writes closed, inspect the PostgreSQL target and fix the installation before retrying.

For routine upgrades keep the maintenance lock and stop the application before taking a [custom-format PostgreSQL dump](https://www.postgresql.org/docs/current/app-pgdump.html).
Capture the matching JAR, revision, unit and nonsecret settings with checksums.
Keep both credentials separately recoverable.
Verify the dump catalogue and checksums before switching.
A failed switch leaves the service stopped with the backup location available.
Use [pg_restore](https://www.postgresql.org/docs/current/app-pgrestore.html) with error handling into a separate empty database and verify ownership, history, new ID allocation and receipt replay with the matching release before resuming writes.
Retain the failed database for inspection and require a full restore rehearsal before real use.

### Separate reference data from demo transactions

Run a production fixture after Flyway and JPA initialization, before the deployment accepts business traffic.
Use the reviewed [reference data](reference-data.md) and the existing domain services for creation, validation, name normalization, generated IDs and booking rules.
Share the starter definitions where they match and keep the demo runner isolated.
The demo’s early return when any owner or client exists is insufficient to detect a partial initialization.

Assign `dan@haywood-associates.co.uk` to Dan only when creating his owner record.
Leave Seb and Andi without mobile access.
Use the existing `InvoicingPeriods.createMonth` domain logic after creating DSP and ECP.
For each client iterate seven months starting with `YearMonth.of(2026, 12)`, independent of the startup date.
Use the existing English month labels and inclusive first and last dates, with a distinct key per client and start date.
Keep December whole for both clients and skip HAL and Home.
Automatic creation during booking and split or merge actions remain [backlog work](../../../planned-changes/README.md).

The fixture checks a durable, uniquely keyed fixture marker on each startup.
Use one transaction for claiming the marker and creating all rows, so rollback leaves no partial catalogue and concurrent initializers cannot duplicate it.
A completed marker makes startup a read-only check and travels with the dump.
On an unmarked database with unexpected business rows, stop for inspection.
Avoid matching renamed owners by guesswork, resetting preferences or granting access again after revocation.
Keep the access policy independent of an owner’s Wicket preference.

## Risks / Trade-offs

- Discarding H2 removes all historical records and server IDs.
  Verify the old host and file path before disposal and exclude any database containing real work from this procedure.
- Recreating Dan generates a new internal owner ID.
  Use the existing Android disconnect and reconnect flow, preserving pending edits.
  If local server references still point at the old owner, keep the mismatch visible and stop without automatically reassigning work.
- H2 tests alone can miss PostgreSQL locking, identifier and type differences.
  Test the packaged application on both fresh and upgraded PostgreSQL stores, including long text and concurrent edits.

## Migration Plan

1. Review the fixture list and rehearse on a disposable Ubuntu installation.
2. Provision local PostgreSQL, stage the release and verify the empty destination and credentials before retiring H2.
3. Stop Timesheet, retire the H2-only configuration and switch the unit, helpers and JAR together.
   Start with private access restricted to the operator.
4. Check migration history, seed values and stable IDs across two starts.
   Verify Wicket, private mobile access and Pixel identity checks before resuming normal access.
5. Demonstrate dump, restore, restart and replay with disposable work before entering real bookings.
   Subsequent recovery uses the matching PostgreSQL release and dump.
