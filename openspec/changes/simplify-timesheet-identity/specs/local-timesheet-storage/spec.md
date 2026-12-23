## MODIFIED Requirements

### Requirement: Initialise durable local records
The app SHALL store clients, projects and allocations on the device without requiring network access, an account or a backend.
Clients and projects SHALL use immutable codes and each allocation SHALL retain its client-generated activity UUID independent of display name, position and time.
An allocation SHALL reference an existing project and retain its description.

#### Scenario: Start offline on a fresh install or upgrade from the prototype
- **WHEN** the user opens the normal app with no prior database in airplane mode
- **THEN** the starter codes include DSP with TDA1 and TDA2, ECP with BA-CM (MNT), BA_CM (ADM), BA-CP-EINVFR, BA-CP-GRANIM, BA-CS (INCIDENTS), BA-M-ESTUIX, DP-CM-PFMAIN and DP-CP-UPGDT, HAL with HAL ADMIN and CAUSEWAY, and HOME with DOMESTIC
- **AND** Home alone starts excluded from client totals
- **AND** today contains no sample allocations

#### Scenario: Reopen an edited entry
- **WHEN** the user has Alpha and Beta assigned to DSP and creates an Alpha entry at 09:00, extends it to 10:00, changes its project to Beta and description to Review, waits for save and restarts on the same date
- **THEN** the same allocation UUID appears once at 09:00–10:00 with description Review and the original Beta project code
- **AND** both project codes remain unchanged

#### Scenario: Reopen an intentionally empty day
- **WHEN** the only entry is deleted and the user restarts after the deletion is saved
- **THEN** the day remains empty and the projects remain available

### Requirement: Upgrade existing project records
The app SHALL install the starter catalogue once by confirmed codes, retaining assignments and preferences and filling missing links for confirmed starter projects.
The app SHALL remove only unused, unmodified original placeholders and deactivate unmodified placeholders with saved work, retaining Domestic.
The app SHALL preserve retained project references, names subject to catalogue alignment, colours, positions, allocation references and all saved allocation fields when upgrading the offline database.
Version 1 projects SHALL receive no aliases.
Except for retiring original placeholders, upgrades SHALL preserve active status and aliases.
The app SHALL preserve stored data on migration failure and allow retry.

#### Scenario: Upgrade a populated installation
- **WHEN** a user upgrades a version 1 database with entries on two dates and opens the app offline
- **THEN** both days retain their original entries and project identities
- **AND** reopening after renaming TDA1 retains the new name without seeding another TDA1

### Requirement: Commit project changes atomically
The app SHALL save each project including its description and colour as one local transaction, prevent competing submissions and display only committed changes on the timeline.
A failed save SHALL preserve the draft for retry or cancellation.
A stale change SHALL never overwrite a newer project or create an assignment to a project that has become inactive.

#### Scenario: Recover from a partial save
- **WHEN** a storage failure interrupts a rename while changing its description and colour
- **THEN** the old name, colour and description remain together on disk and the draft remains available

#### Scenario: Retry a creation with a lost acknowledgement
- **WHEN** a save commits Borealis but its acknowledgement is lost and the user retries
- **THEN** the same project code occurs once with the saved description and colour after restart

#### Scenario: Reject an obsolete assignment
- **WHEN** a stale palette action submits a new allocation after its project has become inactive
- **THEN** the allocation is rejected and the palette refreshes without changing the day

#### Scenario: Reject a stale first assignment
- **WHEN** two drafts try to assign the same unresolved project to different clients
- **THEN** the first committed client remains and the second save changes no project fields
- **AND** an attempt to clear the client also fails without changing the record

### Requirement: Upgrade and persist ticket relationships offline

The local store SHALL enforce global ticket number uniqueness and store distinct comma-separated numbers directly on each allocation, rejecting missing or cross-client references.
The upgrade SHALL preserve existing records without deriving tickets from notes or changing time totals.
Removing an activity SHALL remove its links while retaining reusable tickets.

#### Scenario: Upgrade an existing installation
- **WHEN** a version 5 installation with a note containing PF-123, inactive projects and saved time upgrades offline
- **THEN** existing IDs, activity fields, client settings and totals are unchanged and all activities have zero tags

#### Scenario: Reuse an unlinked ticket
- **WHEN** the last activity using a ticket is deleted and the app restarts offline
- **THEN** search still finds the ticket with the same ID and details and the deleted activity remains absent

### Requirement: Commit the ticket draft and day atomically

A save SHALL validate the current client, project and ticket identities and commit selected new tickets, shared detail changes, link additions and removals and activity changes in one transaction.
History restoration SHALL restore exact ticket numbers while retaining current shared details.
The store SHALL reject stale writes without silently overwriting a competing edit or publishing partial results.

#### Scenario: Roll back and retry
- **WHEN** a save fails after inserting a ticket but before linking it to the activity
- **THEN** no partial edit or ticket remains and the draft can be retried without advancing history
- **AND** a retry verified after a lost acknowledgement produces one ticket, one link and one activity history step

#### Scenario: Race a duplicate creation or submit incompatible links
- **WHEN** a draft contains a different client’s ticket or another writer creates a matching ticket before Save
- **THEN** the stale draft cannot create a cross-client link or duplicate ticket
- **AND** the user can correct the draft against the refreshed catalogue

#### Scenario: Keep shared details current
- **WHEN** a ticket title changes after a link is removed and Undo restores that link
- **THEN** the restored number displays the latest title

### Requirement: Preserve existing catalogue data during alignment

The sample and durable stores SHALL enforce the same client ownership and catalogue checks against current records before committing a write.
The app SHALL preserve existing identifiers, assignments, client names, aliases, inactive status, palette order, settings, details, links, bookings and totals when opening existing data.
Legacy values outside the new limits SHALL remain readable and unrelated edits SHALL remain possible.
The upgrade SHALL uppercase project codes and ticket numbers and rebuild keys atomically, stopping for explicit resolution of collisions.
Fresh and upgraded catalogues SHALL use BA-CM (MNT) and BA_CM (ADM) for the former BA-CM (maint) and BA-CM (admin) examples.

#### Scenario: Open a populated version 6 database
- **WHEN** two DSP tickets with distinct UUIDs and existing links now share one uppercase code
- **THEN** conversion stops with both original records and their references intact
- **AND** retry after explicit correction preserves both tickets and all totals

#### Scenario: Reject an invalid direct write
- **WHEN** a caller bypasses the form and submits a duplicate canonical project code or an overlong new client name
- **THEN** the store rejects the write without publishing partial state

### Requirement: Commit standalone ticket actions safely

The store SHALL validate identity, ownership, uniqueness and current references when applying standalone ticket changes.
It SHALL serialize these actions with draft and history changes and reject stale or newly referenced deletions without partial writes.
Failures SHALL permit retry without duplicating records or altering activity history.

#### Scenario: Link before deletion commits
- **WHEN** another edit links a ticket after the list loads but before deletion commits
- **THEN** the transaction retains the ticket and its new link and the refreshed list explains the restriction

#### Scenario: Recover a creation
- **WHEN** a ticket save commits but its acknowledgement is lost and the user retries
- **THEN** one ticket with the original number and details is available and no activity history step was added

### Requirement: Preserve local and server identities offline

Android SHALL retain local storage keys independently of business keys and preserve known server references and exact revisions for mapped records.
Offline upgrade SHALL preserve existing values, relationships and operations without inventing remote identities or ticket amounts.

#### Scenario: Upgrade a populated database

- **WHEN** a version 10 database with linked tickets, edited catalogue details and queued changes upgrades and reopens offline
- **THEN** legacy references, ticket numbers, dates, durations and catalogue details survive with unknown server references left unset
- **AND** the upgrade creates no pending work and removes none

#### Scenario: Reopen a mapped day in an isolated test database

- **WHEN** a known empty day and a populated day with nullable notes and a revision of 9007199254740993 are stored and reopened
- **THEN** the empty day remains distinguishable from an absent date
- **AND** server IDs, the exact revision and null values survive independently of display defaults
