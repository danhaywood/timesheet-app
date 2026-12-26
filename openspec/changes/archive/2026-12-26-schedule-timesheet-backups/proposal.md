# Schedule PostgreSQL backups on the Ubuntu mini

## Why

Bookings entered between deployments currently depend on someone remembering to run a manual backup.
A nightly local recovery point limits that gap to roughly a day when runs succeed and gives the operator a way to spot failures.

## What Changes

- Provide explicit installation and removal of a root cron job at 03:15 local time on the mini.
- Reuse the locked [backup procedure](../../../../backend/runbook-backend-deploy.md#10-back-up-and-prove-you-can-recover), including a brief interruption to web and mobile access while the backend is stopped.
- Verify the bundle and backend recovery before rotating the last seven successful scheduled backups.
- Preserve manual and upgrade backups and provide local logs and a status command for failed or missed runs.
- Document unattended testing and rehearse recovery against an isolated PostgreSQL instance.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `postgresql-deployment` gains scheduled local backups, retention and operator checks.

## Impact

Changes affect deployment helpers, their tests and the [mini runbook](../../../../backend/runbook-backend-deploy.md).
The mini needs cron and space for full release bundles including an incoming backup.
Application APIs, schemas, Android and existing recovery commands are unchanged.
[Encrypted Google Drive replication](../../../planned-changes/back-up-timesheets-to-google-drive/proposal.md) remains separate.
