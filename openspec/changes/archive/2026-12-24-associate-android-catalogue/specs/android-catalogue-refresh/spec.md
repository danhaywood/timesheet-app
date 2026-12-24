## MODIFIED Requirements

### Requirement: Request an authorised catalogue from Local

Android SHALL offer **Refresh catalogue** in Local overflow on the working timeline and require an established installation baseline and matching verified connection before downloading.
It SHALL fetch one complete authorised catalogue per explicit refresh through the validated MyCatalogue read with empty variables without uploading or importing weekly data.

An installation awaiting association SHALL route the response to review before applying any catalogue changes.

#### Scenario: Request a refresh safely

- **WHEN** Dan requests refresh twice while the first request is running and rotates the phone
- **THEN** one download runs with accessible progress and the existing save state and pending count remain visible
- **AND** selection, unfinished edits and write recovery cannot be displaced by refresh

#### Scenario: No usable connection or baseline

- **WHEN** Dan requests refresh while disconnected or using a migrated store without a shared baseline
- **THEN** the app explains the missing prerequisite and offers Connection when appropriate
- **AND** no import, reset or automatic setup occurs and offline editing remains available

### Requirement: Apply clean records by stable identity

Android SHALL verify dataset continuity and record generations, match client and project codes and normalised ticket numbers, preserve existing local IDs and permanent ownership and apply accepted changes with their references and baseline in one transaction.
It SHALL advance verified generations and retain deletion evidence atomically with accepted changes.
It SHALL preserve ordered aliases, nullable fields, visibility, palette order and exact server revisions.

#### Scenario: Download a new unused project twice

- **WHEN** a refresh returns a new excluded client, its unused project with aliases and two tickets numbered 001 and WI#001 while the independent Server preview contains bookings
- **THEN** all new catalogue records are linked once to the correct local identities without importing bookings, day references or queue entries
- **AND** repeating the same refresh produces no durable changes

#### Scenario: Retire and restore a project

- **WHEN** the web retires TDA1 and later restores it and Dan refreshes after each change
- **THEN** the palette hides and restores the same project in its supplied position
- **AND** historical allocations, ticket links and recorded time survive both refreshes
