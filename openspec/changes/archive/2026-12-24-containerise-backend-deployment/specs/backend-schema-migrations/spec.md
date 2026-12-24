## MODIFIED Requirements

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
