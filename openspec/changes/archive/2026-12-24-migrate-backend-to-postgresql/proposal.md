## Why

The Ubuntu Mac mini still holds disposable H2 rehearsal data.
Starting fresh on PostgreSQL now lets us establish the production database and prove recovery before entering real timesheets.

## What Changes

- **BREAKING** Use a local PostgreSQL database for production with a dedicated role and credentials supplied by systemd.
  Keep H2 for local demos and fast tests.
- **BREAKING** Discard the old H2 fixtures, bindings and receipts during the first switch.
  Skip the intermediate H2 Flyway release, data transfer, H2 backup and H2 rollback.
- Check the [reference data fixture](reference-data.md) on startup and seed once per PostgreSQL database.
  Assign Dan’s Tailscale login only on creation and verify Android reconnection against the new server identity.
- Seed seven whole calendar months each for DSP and ECP from December 2026 through June 2027 inclusive.
  Leave HAL and Home without invoicing periods and preserve subsequent edits and deletions.
- Run engine-specific Flyway SQL and exercise the production configuration with real PostgreSQL.
- Replace the H2 deployment, reset and backup procedures with PostgreSQL installation, verified dumps, upgrade checks and restore into a separate empty database.
  Preserve the existing private Tailscale route and Wicket sign-in.

## Capabilities

### New Capabilities

- `postgresql-deployment` covers local provisioning, the one-time clean switch, reference data, operational checks, backup and recovery on the mini.

### Modified Capabilities

- `backend-schema-migrations` selects migrations by database engine and verifies persistence and recovery on PostgreSQL.

## Impact

Affects backend dependencies, mappings, integration tests, deployment helpers, systemd and the [runbook](../../../../backend/runbook-backend-deploy.md).
The GraphQL contract, Web and Android code, local Android data and Tailscale policy stay unchanged.
The [deployment roadmap](../../../planned-changes/README.md#deployment-on-the-ubuntu-mac-mini) keeps scheduled backups and Google Drive replication separate.
