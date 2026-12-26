## Context

The mini runs PostgreSQL 16 and the backend in Docker Compose.
The [maintenance helper](../../../../backend/deploy/maintenance.py) already saves the installed image, pauses the backend, records catalogue identity, dumps the selected database and verifies the release bundle.
It prints verification success before restarting the backend.
Recovery accepts private root-owned directories directly under `/var/backups/timesheet`.

## Goals / Non-Goals

- Make a recoverable local backup every night and make missed windows visible.
- Preserve manual maintenance, restore compatibility and the current database selection after recovery.
- Exclude H2, remote notifications, off-site replication, point-in-time recovery and changes to the application.

## Decisions

### Install one managed crontab file

Use `15 3 * * * root` in `/etc/cron.d/timesheet-backup` with a fixed system PATH, private umask, absolute command paths and a known working directory.
03:15 avoids the UK clock change and is an assumed quiet time.
A dedicated file allows repeatable installation and removal without rewriting root’s personal crontab.
Check the host, cron service and installed deployment before enabling it.
Install the Python entry point and required deployment modules together under root-owned `/usr/local/lib/timesheet-backup` with no imports from the operator’s clone.
Refresh through the same explicit installer under the maintenance lock when helpers change and refuse to overwrite unrelated files.

### Reuse the standalone snapshot path

Take the existing nonblocking maintenance lock once around live checks, snapshot, restart checks and rotation.
Call the shared snapshot function with resume enabled so a later upgrade or restore automatically determines the next database and image.
A separate live dump would lose the existing release and catalogue consistency checks.
On a stop or dump error attempt to resume the previously running backend and report any recovery failure.
Allow bounded startup time and verify readiness and the expected running release before declaring success.
Never interfere with another maintenance operation or start a backend deliberately left stopped.

### Retain seven successful scheduled bundles

Write an atomic root-only completion marker inside the verified directory after readiness succeeds.
Bind it to the directory basename, UTC completion time and checksum manifest digest.
Keep the existing five payload files and SHA256SUMS unchanged.
Only consider direct, private root-owned directories with valid markers and expected contents for rotation.
Skip links, unexpected entries and unmarked snapshots regardless of age.
Order by completion time and protect the new bundle and the six preceding successes.
Do no pruning on lock contention, failed verification or failed restart.
Report cleanup failures separately and retry cleanup after the next success.
Count-based retention keeps a week of normal runs even after outages.

### Expose local health

Log timestamped attempts and outcomes under a stable journal tag without credentials or dump contents.
Use a read-only status command to compare the newest intact scheduled success with the most recent local 03:15 deadline allowing one hour for completion.
Use the installation time for the first expected run and preserve it on refresh.
Report the latest attempt, last success path and time, and any cleanup warning.
Return nonzero on failure, missing or corrupt expected evidence, or overdue success.
A later lock rejection must remain visible without replacing an in-flight run’s completion record.
An on-demand check works even if cron itself stopped.
There is no automatic daytime catch-up or external alert.

## Risks / Trade-offs

- Nightly downtime → document the interruption and measure it during rehearsal.
- Full image archives consume disk → budget for eight bundles plus manual, upgrade and incomplete sets and document inspection after disk errors.
- Same-host storage cannot cover disk loss → keep encrypted off-site copies on the roadmap.
- Status needs an operator → include the check in routine maintenance and explain journal inspection and safe retry.

## Migration Plan

Check cron, timezone, free space and backend health, then explicitly install and rehearse the scheduled command with a minimal environment.
Confirm the first real cron run and restore its dump on a disposable PostgreSQL 16 instance with separate storage.
Compare catalogue identifiers, Flyway history, bookings and receipts without activating the copy on the mini.
To disable, remove the managed schedule and helpers under lock while preserving all bundles, history and unrelated jobs.

## Open Questions

Are 03:15 local time and seven successful runs suitable for the mini’s usage and available disk space?
