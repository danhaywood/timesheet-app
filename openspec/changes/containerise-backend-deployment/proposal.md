## Why

The Ubuntu Mac mini still runs disposable H2 data, so we can move straight to containerised PostgreSQL before the first real booking.
Building the editor and backend together in Docker removes the need to maintain separate Java, Maven, PostgreSQL and Timesheet systemd installations on the mini.

## What Changes

- **BREAKING** Replace the [native deployment procedure](../../../backend/runbook-backend-deploy.md) with Docker Compose for the backend and PostgreSQL 16.
  Support fresh installations and a guarded one-time switch from the existing H2 service.
- Build a revision-labelled Java 21 image from the deployment clone, including the weekly editor and both Flyway histories.
  Keep the familiar build and upgrade commands, including optional test skipping.
- Keep Tailscale Serve on Ubuntu and both application and database ports private.
  Preserve the existing Wicket password, Serve origin and mobile identity checks during cutover.
- Initialise a persistent PostgreSQL volume with restricted application credentials and keep the existing once-only [reference fixture](../archive/2026-12-24-migrate-backend-to-postgresql/reference-data.md).
- Preserve verified pre-upgrade dumps, guarded activation and recovery into a separate database using the exact saved image and configuration.
- Add a separate runbook step and guarded `backend/deploy/decommission-native.sh` command to retire the old installation after verifying Compose.
  Preserve credentials, Tailscale, backups, the deployment clone and personal SDKMAN installations.

## Capabilities

### New Capabilities

- `containerised-backend` defines the image build, Compose lifecycle, release selection and native service retirement on the mini.

### Modified Capabilities

- `postgresql-deployment` covers container provisioning, storage, the H2 switch and portable recovery bundles.
- `backend-schema-migrations` defines recovery with a matching image and Compose settings after failed migrations.

## Impact

Changes deployment files, operational tests, the backend guide and the Ubuntu runbook.
The local IntelliJ and H2 workflow, domain model, Flyway SQL, Android and web contracts, and Tailscale policy stay unchanged.
Moving data from an existing native PostgreSQL installation, CI image publishing, scheduled backups and Google Drive replication are outside this change.
