## 1. Scheduled snapshot

- [x] 1.1 Add a scheduled entry point using the installed settings, shared maintenance lock and standalone snapshot routine.
- [x] 1.2 Check restart readiness and release identity with a bounded wait and report recovery failures while preserving manual and upgrade behaviour.
- [x] 1.3 Record private atomic success markers and rotate only eligible scheduled bundles after success, retaining seven.

## 2. Operations

- [x] 2.1 Record attempts and outcomes locally with a journal tag and durable timestamps without exposing secrets.
- [x] 2.2 Add a read-only status command checking integrity, last success, latest failure, cleanup and missed windows with a one-hour grace period.
- [x] 2.3 Implement repeatable installation, refresh and removal of root-owned helpers and the 03:15 cron file with host, ownership and cron checks.

## 3. Verification and runbook

- [x] 3.1 Test minimal cron execution without the checkout, duplicate installation, safe removal, unrelated files, lock contention and release changes.
- [x] 3.2 Exercise dump, checksum, restart and cleanup failures, eighth-run rotation, symlinks and preservation of manual, upgrade and incomplete backups.
- [x] 3.3 Test first installation, refresh, missed deadlines, UK clock changes, corrupt backups and recovery after a failed attempt using controlled time.
- [x] 3.4 Rehearse scheduled backup and isolated PostgreSQL 16 restore with fixture data and compare catalogue identity, Flyway history, bookings and receipts while verifying the original deployment remains selected.
- [x] 3.5 Update runbook step 10 with prerequisites, space estimates, downtime, installation, refresh, first cron run checks, status, logs, retries, isolated recovery and removal.
