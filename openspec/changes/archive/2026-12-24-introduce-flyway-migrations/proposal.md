## Why

The [backend](../../../../backend/webapp/src/main/resources/application.properties) lets EclipseLink create tables and has no record of which schema changes have run.
Before the first real booking or import on the Ubuntu mini, we need repeatable upgrades and a proven way to recover a saved week.

## What Changes

- Use Flyway to create and upgrade the H2 schema before Causeway uses JPA in demo, integration tests and production.
- Version reviewed SQL as `Vyyyymmdd_hhMM__xxxx.sql` and keep applied migrations immutable.
- **BREAKING** Refuse to start on an existing nonempty schema without Flyway history, even if its tables contain no rows.
  Back up the mini’s disposable rehearsal store and deliberately select a fresh store for the first installation.
- Verify a subsequent migration preserves bookings, login bindings and safe retries.
- Update the deployment scripts and [runbook](../../../../backend/runbook-backend-deploy.md#11-upgrade-or-roll-back) to prevent an older JAR from opening a potentially changed database after a failed upgrade.
  Rehearse restoring the database and matching release before accepting real data.

## Capabilities

### New Capabilities

- `backend-schema-migrations` covers versioned database creation, upgrade validation, refusal of unmanaged schemas and recovery.

### Modified Capabilities

None.
The existing [restart and receipt guarantees](../../../specs/timesheet-web-api/spec.md) continue to apply.

## Impact

Changes affect backend Maven dependencies, SQL resources, EclipseLink configuration, backend tests and operation of the [Ubuntu mini](../../../planned-changes/README.md#deployment-on-the-ubuntu-mac-mini).
The production H2 path, Android storage, GraphQL contract and Web editor stay unchanged.
[PostgreSQL](../../../planned-changes/migrate-backend-to-postgresql/proposal.md) and scheduled backups remain separate work.
