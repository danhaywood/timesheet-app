## MODIFIED Requirements

### Requirement: Initialise durable local records
The app SHALL store clients, projects and allocations on the device without requiring network access, an account or a backend.
Each client, project and allocation SHALL have a stable client-generated UUID independent of display name, position and time.
An allocation SHALL reference an existing project and retain its description.

#### Scenario: Start offline on a fresh install or upgrade from the prototype
- **WHEN** the user opens the normal app with no prior database in airplane mode
- **THEN** the catalogue contains DSP with TDA1 and TDA2, ECP with BA-CM (maint), BA-CM (admin), BA-CP-EINVFR, BA-CP-GRANim, BA-CS (incidents), BA-M-ESTUIX, DP-CM-PFMAIN and DP-CP-UPGDT, HAL with HAL admin and Causeway, and Home with Domestic
- **AND** Home alone starts excluded from client totals
- **AND** today contains no sample allocations

#### Scenario: Reopen an edited entry
- **WHEN** the user has Alpha and Beta assigned to DSP and creates an Alpha entry at 09:00, extends it to 10:00, changes its project to Beta and description to Review, waits for save and restarts on the same date
- **THEN** the same allocation UUID appears once at 09:00–10:00 with description Review and the original Beta project UUID
- **AND** both project UUIDs remain unchanged

#### Scenario: Reopen an intentionally empty day
- **WHEN** the only entry is deleted and the user restarts after the deletion is saved
- **THEN** the day remains empty and the projects remain available

### Requirement: Upgrade existing project records
The app SHALL install the starter catalogue once, reusing existing normalised names, retaining existing assignments and preferences and filling missing links for matching starter projects.
The app SHALL remove only unused, unmodified original placeholders and deactivate unmodified placeholders with saved work, retaining Domestic.
The app SHALL preserve retained project UUIDs, names, colours, positions, allocation references and all saved allocation fields when upgrading the offline database.
Version 1 projects SHALL receive no aliases.
Except for retiring original placeholders, upgrades SHALL preserve active status and aliases.
The app SHALL preserve stored data on migration failure and allow retry.

#### Scenario: Upgrade a populated installation
- **WHEN** a user upgrades a version 1 database with entries on two dates and opens the app offline
- **THEN** both days retain their original entries and project identities
- **AND** reopening after renaming TDA1 retains the new name without seeding another TDA1

## ADDED Requirements

### Requirement: Convert client labels without losing recorded work

The upgrade SHALL create one stable client per distinct normalised nonblank label, retaining the first cleaned spelling in project order.
Migrated projects with blank labels outside the starter catalogue SHALL remain unassigned if retained.
The app SHALL prevent dangling links and commit the migration atomically without inserting demonstration allocations.

#### Scenario: Upgrade mixed project data
- **WHEN** a version 3 database contains “North Star”, “ north  STAR ”, a blank label and a missing label on two custom projects across active and inactive projects
- **THEN** the first two projects reference one North Star client and the other two await assignment
- **AND** reopening preserves those identities, aliases, statuses, project order and saved allocations

#### Scenario: Recover after a migration failure
- **WHEN** migration fails after creating a client
- **THEN** the prior database remains intact and retry creates exactly one client per distinct nonblank key
