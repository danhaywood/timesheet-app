# Back up timesheets to Google Drive

## Why

All seven [nightly recovery points](../archive/2026-12-26-schedule-timesheet-backups/proposal.md) share the Ubuntu mini’s disk.
Losing the mini would also lose the database dumps and the application images needed to recover them.

## What Changes

- Add an opt-in rclone job that copies complete verified scheduled bundles into dated Google Drive directories with client-side encryption.
- Verify each copy by reading it back before advertising it for recovery.
- Retry independently of the local backup and report stale or failed uploads without stopping the backend.
- Propose keeping fourteen verified remote bundles with explicit operator approval for pruning.
- Document headless setup, separate custody of keys and recovery on an isolated replacement host without the original volume.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `postgresql-deployment` gains encrypted off-site copies, independent retention, health checks and replacement-host recovery.

## Impact

The change affects deployment helpers, deployment tests and [runbook step 10](../../../backend/runbook-backend-deploy.md#10-back-up-and-prove-you-can-recover).
Enabling it requires rclone, Google Drive access, storage quota, local staging space and independently recoverable secrets.
The existing local schedule, application contracts, database schema and Android client stay unchanged.
