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
