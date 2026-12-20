## MODIFIED Requirements

### Requirement: Initialise durable local records
The app SHALL store clients, projects and allocations on the device without requiring network access, an account or a backend.
Each client, project and allocation SHALL have a stable client-generated UUID independent of display name, position and time.
An allocation SHALL reference an existing project and retain its description.

#### Scenario: Start offline on a fresh install or upgrade from the prototype
- **WHEN** the user opens the normal app with no prior database in airplane mode
- **THEN** the catalogue starts empty and the palette offers project creation with inline client creation
- **AND** today contains no sample allocations

#### Scenario: Reopen an edited entry
- **WHEN** the user has Alpha and Beta assigned to DSP and creates an Alpha entry at 09:00, extends it to 10:00, changes its project to Beta and description to Review, waits for save and restarts on the same date
- **THEN** the same allocation UUID appears once at 09:00–10:00 with description Review and the original Beta project UUID
- **AND** both project UUIDs remain unchanged

#### Scenario: Reopen an intentionally empty day
- **WHEN** the only entry is deleted and the user restarts after the deletion is saved
- **THEN** the day remains empty and the projects remain available

### Requirement: Upgrade existing project records
The app SHALL preserve project UUIDs, names, colours, positions, allocation references and all saved allocation fields when upgrading the offline database.
Projects from version 1 SHALL start active with no aliases.
Later upgrades SHALL preserve active status and aliases.
The app SHALL preserve stored data on migration failure and allow retry.

#### Scenario: Upgrade a populated installation
- **WHEN** a user upgrades a version 1 database with entries on two dates and opens the app offline
- **THEN** all six projects appear once with their original identities and both days retain their original entries
- **AND** reopening after renaming Alpha retains the new name without seeding another Alpha

## ADDED Requirements

### Requirement: Convert client labels without losing recorded work

The upgrade SHALL create one stable client per distinct normalised nonblank label, retaining the first cleaned spelling in project order.
Only migrated projects with missing or blank labels SHALL start without a client.
The app SHALL prevent dangling links and commit the migration atomically without inserting demonstration data.

#### Scenario: Upgrade mixed project data
- **WHEN** a version 3 database contains “North Star”, “ north  STAR ”, a blank label and a missing label across active and inactive projects
- **THEN** the first two projects reference one North Star client and the other two await assignment
- **AND** reopening preserves those identities, aliases, statuses, project order and saved allocations

#### Scenario: Recover after a migration failure
- **WHEN** migration fails after creating a client
- **THEN** the prior database remains intact and retry creates exactly one client per distinct nonblank key
