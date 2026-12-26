# PostgreSQL deployment

## Purpose

Define how to provision, seed, upgrade and recover the private PostgreSQL deployment on the Ubuntu Mac mini.
## Requirements
### Requirement: Run PostgreSQL privately on the mini

The production backend SHALL use a dedicated PostgreSQL 16 container with a persistent named volume and a non-superuser role with privileges confined to the application schema.
The service SHALL load database credentials from protected files separately from the Wicket password and SHALL keep both outside the repository, command lines and logs.

#### Scenario: Private installation

- **WHEN** the operator installs the service on Ubuntu
- **THEN** PostgreSQL accepts the local application connection and exposes no database listener to the LAN, tailnet or public Internet
- **AND** the application remains on loopback behind private Tailscale Serve

#### Scenario: Initialise the data volume

- **WHEN** installation starts PostgreSQL on a new volume
- **THEN** bootstrap creates a dedicated database and restricted login before the backend starts
- **AND** the application receives no PostgreSQL administrator credential

#### Scenario: Protect an existing installation

- **WHEN** a routine upgrade encounters missing or unexpected storage, incomplete bootstrap or a missing fixture marker
- **THEN** it stops without provisioning a replacement database or starting a new backend

#### Scenario: Production connection fails

- **WHEN** either production profile has missing credentials, an incompatible datasource or an unavailable PostgreSQL server
- **THEN** startup fails without accepting traffic or creating an H2 store

### Requirement: Start directly from disposable H2

The first switch SHALL support either a legacy or Flyway-managed rehearsal installation without an H2 upgrade, backup, conversion or import.
The operator SHALL be able to discard the disposable H2 database without disturbing unrelated files, Wicket credentials or the private HTTPS route.

#### Scenario: Cancel the first switch

- **WHEN** the operator declines confirmation or the host, file or service checks fail
- **THEN** no H2 file is removed and no container takes over the backend port

#### Scenario: Replace a rehearsal deployment

- **WHEN** the operator stops the existing application and switches to an empty PostgreSQL database
- **THEN** no H2 owners, catalogue changes, bookings, tickets, receipts or bindings are transferred
- **AND** the old systemd unit stays disabled and the Compose backend uses only the new database on subsequent starts

#### Scenario: Destination already contains data

- **WHEN** the first-switch procedure finds an existing nonempty PostgreSQL schema
- **THEN** it stops before discarding H2 or modifying the destination and directs the operator to inspect the installation

### Requirement: Recover the matching PostgreSQL release

The deployment SHALL support a verified PostgreSQL dump and matching release bundle under the maintenance lock.
The bundle SHALL include the exact backend image archive and image ID, revision, Compose definition, PostgreSQL image identity, nonsecret settings and checksums.
The service SHALL preserve failed data and block writes until recovery has been checked.

#### Scenario: Prepare a routine upgrade

- **WHEN** the operator upgrades a populated PostgreSQL installation
- **THEN** the helper pauses writes, dumps the configured database and checks the dump catalogue, checksums and release revision before switching
- **AND** a missing or invalid backup or image identity mismatch prevents activation

#### Scenario: Recover after local image pruning

- **WHEN** the matching backend image is no longer cached
- **THEN** recovery verifies and loads the saved image without rebuilding from the current checkout

#### Scenario: Restore to a separate empty database

- **WHEN** the operator restores a verified bundle with its matching release and separately held credentials
- **THEN** the restored store preserves Flyway history, owners, bindings, business keys, ticket membership, dates, durations, revisions and receipts
- **AND** a repeated save returns its original receipt and new records receive distinct IDs
- **AND** the failed database remains available for inspection

### Requirement: Seed production reference data idempotently

The backend SHALL invoke the reference fixture on production startup after migration and before accepting business requests.
The fixture SHALL initialize the agreed records atomically and preserve later operator decisions.

#### Scenario: First successful start

- **WHEN** a newly migrated PostgreSQL database starts with no previous fixture execution
- **THEN** it contains active Dan, Seb and Andi with 15-minute, 30-minute and whole-minute rules respectively and Dan has the Wicket preference `owner`
- **AND** the starter catalogue contains DSP, ECP, HAL and HOME with respectively two, eight, two and one projects, including `BA-CM (MNT)` and `BA_CM (ADM)` for ECP
- **AND** DSP uses itemised tickets with prefix `WI#`, other clients allow optional tickets and only Home is excluded from totals
- **AND** only Dan receives an initial Tailscale login of `dan@haywood-associates.co.uk`
- **AND** no demo credentials, tickets, working days, activities or receipts are created

#### Scenario: Seed whole calendar months per client

- **WHEN** the fixture creates the starter clients on first startup
- **THEN** DSP and ECP each have seven distinct invoicing periods, one per month from December 2026 through June 2027 inclusive
- **AND** each period spans the first through last calendar day with its English month and year as the label
- **AND** both December periods span 1–31 December 2026 and both February periods span 1–28 February 2027
- **AND** the database has exactly 14 periods and none belongs to HAL or HOME

#### Scenario: Restart after operator changes

- **WHEN** the operator amends or deletes a period, changes a name, deletes a starter, retires a project or clears Dan’s Tailscale login and the application starts again or opens a restored copy
- **THEN** startup preserves those decisions, existing identifiers and revisions without inserting replacements or issuing new grants

#### Scenario: Interrupted or concurrent initialization

- **WHEN** initial seeding fails midway or two initializers attempt the same fixture
- **THEN** no partial seed is committed and a successful retry leaves exactly one complete fixture

#### Scenario: Unexpected pre-existing business data

- **WHEN** business rows exist without evidence of a completed fixture
- **THEN** the application stops for inspection without changing those records or linking accounts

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

### Requirement: Encrypted scheduled backup export

The deployment SHALL support an independently enabled hourly rclone export of complete verified scheduled bundles to a dedicated Google Drive destination with client-side encryption of contents and names.
Credentials and recovery keys SHALL remain outside version control, transferred bundles and logs.

#### Scenario: Enable and remove the exporter

- **WHEN** the operator installs twice with valid private configuration
- **THEN** one export schedule exists and can run without the checkout
- **AND** removing it preserves local scheduling and both backup sets

#### Scenario: Reject unsafe configuration

- **WHEN** the configured destination bypasses encryption or the credentials are accessible to other users
- **THEN** the exporter fails before transferring data and reports the problem without exposing secrets

#### Scenario: Select an eligible recovery point

- **WHEN** a successful scheduled bundle is available alongside manual, upgrade, linked or incomplete directories
- **THEN** only the eligible scheduled bundle is exported under a unique dated path after verifying its staged contents
- **AND** no backend interruption, new database dump or maintenance lock is required

### Requirement: Verified publication and independent export health

The exporter SHALL check every decrypted file against the source before publishing a completion record.
It SHALL support bounded retries, independent failure reporting and discovery without the original host.

#### Scenario: Interrupted or corrupt transfer

- **WHEN** a transfer is interrupted or a downloaded file differs from the staged source
- **THEN** the attempt is excluded from recovery and the next hourly invocation can retry safely
- **AND** local success, previous verified remote backups and service availability are preserved

#### Scenario: Retry after losing the local acknowledgement

- **WHEN** Drive already holds a verified matching completion for the same source and local acknowledgement is absent
- **THEN** the exporter recognises the existing valid copy without duplicating it
- **AND** conflicting or ambiguous completions cause a visible failure without overwrite

#### Scenario: Missed export or lost source

- **WHEN** an eligible local success remains unverified remotely for two hours, a transfer fails or Drive cannot be checked
- **THEN** independent status returns nonzero and identifies the problem and last known verified export if available
- **AND** an unexported source lost to local rotation remains visible until acknowledged

### Requirement: Independent Drive retention

Remote deletion SHALL require explicit confirmation of a fresh preview and protect the fourteen newest verified remote recovery points.

#### Scenario: Local rotation

- **WHEN** the local scheduler removes a bundle
- **THEN** the remote copy remains available without relying on the original directory

#### Scenario: Confirm a safe prune

- **WHEN** fifteen verified copies exist and the operator confirms the unchanged preview after verification
- **THEN** only the oldest eligible copy is removed and unrelated and incomplete entries remain untouched
- **AND** a changed preview or failed verification prevents deletion

### Requirement: Recover on replacement storage

The deployment SHALL provide a recovery procedure using a downloaded verified bundle and separately held credentials without relying on the original host, volume or local transfer history.

#### Scenario: Restore the matching release privately

- **WHEN** an operator recovers a verified bundle on fresh isolated PostgreSQL 16 storage
- **THEN** the saved application image, database migrations, bookings and operation receipts match the source
- **AND** replacement preserves dataset identity, rotates restore identity and keeps mobile writes blocked pending review

#### Scenario: Reject an unsafe recovery

- **WHEN** keys are wrong, contents are incomplete or damaged, or the required image identity cannot be verified
- **THEN** recovery stops before activation and leaves existing deployments untouched
