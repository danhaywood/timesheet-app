## ADDED Requirements

### Requirement: Managed nightly PostgreSQL backup

The mini SHALL support explicit, repeatable installation and removal of one root cron job at 03:15 host local time.
It SHALL run unattended with absolute paths and root-controlled code independent of the Git checkout.

#### Scenario: Refresh and remove the schedule

- **WHEN** the operator installs twice on a healthy mini with cron running
- **THEN** one job remains and a minimal cron environment can run it without access to the checkout
- **AND** removing the schedule preserves existing backups and unrelated jobs

#### Scenario: Back up the selected release

- **WHEN** the scheduled command runs after a release switch or database recovery
- **THEN** it takes the shared maintenance lock and snapshots the currently selected database and matching installed release
- **AND** it verifies checksums, image identity, release metadata and dump catalogue and confirms backend readiness after restart before recording success

#### Scenario: Maintenance is busy

- **WHEN** another maintenance command holds the lock
- **THEN** the job reports failure without stopping services, writing a snapshot or rotating backups

#### Scenario: Snapshot or startup fails

- **WHEN** a scheduled backup fails after attempting to stop the running backend
- **THEN** the helper attempts to resume the original release and reports any restart failure
- **AND** no scheduled success is recorded and all earlier backups remain intact

### Requirement: Retain verified scheduled recovery points

The scheduler SHALL rotate only positively identified successful scheduled bundles after a new successful backup.
The bundles SHALL remain compatible with the existing restore procedure.

#### Scenario: Eighth successful scheduled run

- **WHEN** an eighth successful scheduled bundle is recorded
- **THEN** the seven newest successful scheduled bundles remain after normal cleanup
- **AND** manual, upgrade, incomplete, unrecognised and linked entries remain untouched

#### Scenario: Recovery rehearsal

- **WHEN** a verified scheduled dump is restored into an isolated PostgreSQL instance
- **THEN** the saved catalogue identity, migration history, bookings and operation receipts match the source snapshot
- **AND** the running deployment and its database selection remain unchanged

### Requirement: Local backup health

The deployment SHALL log scheduled outcomes locally and provide a read-only status check independent of cron showing the latest attempt and last verified scheduled backup.
The check SHALL report failures and overdue backups with a nonzero exit status.

#### Scenario: No run occurred

- **WHEN** an hour has elapsed since a scheduled time after installation without a successful backup for that window
- **THEN** the check reports the missed run even if cron wrote no log or a manual backup succeeded

#### Scenario: Failure after an earlier success

- **WHEN** the latest attempt fails or the newest scheduled bundle fails integrity checks
- **THEN** status reports the problem and identifies the last intact scheduled backup if one exists

#### Scenario: Cleanup fails

- **WHEN** an expired backup cannot be removed
- **THEN** the new verified backup remains available and status reports a cleanup failure separately
