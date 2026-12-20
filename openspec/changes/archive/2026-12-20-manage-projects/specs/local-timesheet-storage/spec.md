## ADDED Requirements

### Requirement: Upgrade existing project records
The app SHALL preserve project UUIDs, names, colours, positions, allocation references and all saved allocation fields when upgrading the offline database.
Existing projects SHALL start active with no aliases.
The app SHALL preserve stored data on migration failure and allow retry.

#### Scenario: Upgrade a populated installation
- **WHEN** a user upgrades a version 1 database with entries on two dates and opens the app offline
- **THEN** all six projects appear once with their original identities and both days retain their original entries
- **AND** reopening after renaming Alpha retains the new name without seeding another Alpha

### Requirement: Commit project changes atomically
The app SHALL save each project and its aliases as one local transaction, prevent competing submissions and display only committed changes on the timeline.
A failed save SHALL preserve the draft for retry or cancellation.
A stale change SHALL never overwrite a newer project or create an assignment to a project that has become inactive.

#### Scenario: Recover from a partial save
- **WHEN** a storage failure interrupts a rename between updating the project and writing its aliases
- **THEN** the old name, colour and aliases remain together on disk and the draft remains available

#### Scenario: Retry a creation with a lost acknowledgement
- **WHEN** a save commits Borealis but its acknowledgement is lost and the user retries
- **THEN** the same UUID occurs once with the complete alias set after restart

#### Scenario: Reject an obsolete assignment
- **WHEN** a stale palette action submits a new allocation after its project has become inactive
- **THEN** the allocation is rejected and the palette refreshes without changing the day
