# Backend schema migrations

## Purpose

Define how Flyway creates and upgrades the backend H2 schema, preserves bookings and receipts, and supports recovery after a failed deployment.

## Requirements

### Requirement: Create the backend schema through Flyway

The backend SHALL use the same packaged Flyway migrations on its application datasource before JPA initialization in the demo, integration test and production profiles.
EclipseLink SHALL perform no schema creation or updates.

#### Scenario: Start production on an empty store

- **WHEN** the production release starts on an empty file-backed H2 database
- **THEN** the initial SQL migration creates the mapped schema, constraints, indexes and ID generation objects and records one successful history entry
- **AND** the application accepts requests only after migration succeeds and contains no demo business data

#### Scenario: Start the in-memory application

- **WHEN** demo or integration tests start with an empty in-memory database
- **THEN** the production migrations create the schema before fixture loading or domain access
- **AND** demo data is installed only under the demo configuration

#### Scenario: Restart a current store

- **WHEN** the same release reopens a migrated database containing a saved week
- **THEN** validation succeeds without repeating a migration or duplicating records
- **AND** new records receive distinct IDs

### Requirement: Maintain an ordered immutable migration history

Versioned SQL files SHALL follow `Vyyyymmdd_hhMM__xxxx.sql` with a valid UTC calendar date, 24-hour time to the minute and a nonempty description.
Each new version SHALL be unique and later than all previously released versions.
Released files SHALL remain unchanged.

#### Scenario: Check migration filenames and release order

- **WHEN** verification checks a release following `V20261224_1435__create_timesheet_schema.sql`
- **THEN** it accepts `V20261224_1436__add_booking_index.sql`
- **AND** it rejects malformed names, impossible dates or times, duplicate timestamps and additions before the released version

#### Scenario: Reject incompatible history

- **WHEN** an applied migration has a different checksum, is missing from the JAR or is newer than the packaged migrations
- **THEN** startup fails before serving requests and the application leaves the recorded history intact for investigation

### Requirement: Preserve business data across upgrades

The backend SHALL apply each pending migration once in version order and retain stored business records and operation replay semantics.

#### Scenario: Upgrade a populated store and retry a save

- **WHEN** a later migration is applied to a file-backed store containing a Tailscale-bound owner, client, project, invoicing period, tagged activity and accepted operation
- **THEN** the week, identities, codes, dates, duration, revisions, ticket numbers and login binding remain available
- **AND** retrying the identical operation returns the original receipt without adding an activity or advancing a revision
- **AND** another restart leaves the upgraded history and business data unchanged

### Requirement: Refuse unsafe initialization and recover failed upgrades

The application SHALL reject nonempty schemas without migration history and stop startup on migration errors.
It SHALL never automatically baseline, clean or repair the database.
An upgrade SHALL require a verified cold snapshot before switching and SHALL prevent automatic reuse of a potentially migrated database by an older JAR.

#### Scenario: Encounter a legacy rehearsal database

- **WHEN** a schema contains existing application tables without Flyway history, even with zero rows
- **THEN** startup fails without adopting or changing the existing tables or data
- **AND** a fresh start requires a separate empty store or an explicit operator reset

#### Scenario: Backup verification fails

- **WHEN** the deployment cannot verify its pre-upgrade backup and revision
- **THEN** the new release does not start against that database

#### Scenario: A migration or startup check fails after switching

- **WHEN** migration SQL fails or the new release fails its startup checks after a migration could have run
- **THEN** the upgrade reports failure and the verified snapshot location, stops the service and prevents automatic restarts against the failed store
- **AND** the previous JAR does not open that store

#### Scenario: Recover a saved week

- **WHEN** an operator restores the pre-upgrade database with its matching release, unit, environment and credential
- **THEN** the previous release opens the saved week and returns the original operation receipt
- **AND** the failed store remains available separately for inspection
