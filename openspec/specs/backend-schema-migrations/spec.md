# Backend schema migrations

## Purpose

Define how Flyway manages separate PostgreSQL and H2 histories, preserves bookings and receipts, and supports recovery after a failed deployment.
## Requirements
### Requirement: Create the backend schema through Flyway

The backend SHALL run exactly the packaged Flyway migrations for the configured engine before JPA initialization.
Production and its integration tests SHALL use PostgreSQL while in-memory demos and fast H2 tests SHALL use H2.
EclipseLink SHALL perform no schema creation or updates.

#### Scenario: Start production on an empty store

- **WHEN** the production release starts on an empty PostgreSQL database
- **THEN** the initial SQL migration creates the mapped schema, constraints, indexes and ID generation objects and records one successful history entry
- **AND** the application accepts requests only after migration succeeds and contains no demo business data

#### Scenario: Start the in-memory application

- **WHEN** the demo or fast H2 tests start with an empty in-memory database
- **THEN** the H2 migrations create the schema before fixture loading or domain access
- **AND** demo data is installed only under the demo configuration

#### Scenario: Restart a current store

- **WHEN** the same release reopens a migrated database containing a saved week
- **THEN** validation succeeds without repeating a migration or duplicating records
- **AND** new records receive distinct IDs

### Requirement: Maintain an ordered immutable migration history

Versioned SQL files SHALL follow `Vyyyymmdd_hhMM__xxxx.sql` with a valid UTC calendar date, 24-hour time to the minute and a nonempty description.
Within each engine’s history each new version SHALL be unique and later than all previously released versions.
Released filenames and SQL contents SHALL remain unchanged.

#### Scenario: Package separate engine histories

- **WHEN** release verification compares two PostgreSQL-capable JARs
- **THEN** it verifies each packaged engine independently and rejects missing histories, removed scripts and changes to released SQL
- **AND** the first dual-engine JAR preserves the released H2 migration without applying it to PostgreSQL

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

- **WHEN** a later migration is applied to a PostgreSQL database containing a Tailscale-bound owner, client, project, invoicing period, tagged activity and accepted operation
- **THEN** the week, identities, codes, dates, duration, revisions, ticket numbers and login binding remain available
- **AND** retrying the identical operation returns the original receipt without adding an activity or advancing a revision
- **AND** another restart leaves the upgraded history and business data unchanged

### Requirement: Refuse unsafe initialization and recover failed upgrades

The application SHALL reject nonempty schemas without migration history and stop startup on migration errors.
It SHALL never automatically baseline, clean or repair the database.
A routine PostgreSQL upgrade SHALL require a verified dump with application writes paused before switching and SHALL prevent automatic reuse of a potentially migrated database by an older backend image.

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
- **AND** neither the candidate nor the previous image restarts against that store after a host reboot

#### Scenario: Recover a saved week

- **WHEN** an operator restores a pre-upgrade dump into a separate PostgreSQL database with its matching backend image, Compose definition, settings and separately held credentials
- **THEN** the previous release opens the saved week and returns the original operation receipt
- **AND** the failed store remains available separately for inspection
