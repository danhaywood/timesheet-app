# Local timesheet storage

## Purpose

Keep completed timesheet edits on this device and recover each day consistently after failures and restarts.
## Requirements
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

### Requirement: Keep each interval on its recorded local date
The app SHALL create and resize timeline intervals against its displayed local calendar date with quarter-hour wall-clock endpoints within 05:00–24:00.
The app SHALL also preserve timed work outside the grid and unscheduled work with a null start and exact duration on the recorded date.
An exclusive end at 24:00 SHALL belong to that date.
Changes of device zone or daylight-saving offset SHALL preserve recorded dates and times.

#### Scenario: Save the final slot and start another day
- **WHEN** Gamma is saved from 23:45 to 24:00 on 20 December and the app launches on 21 December
- **THEN** the new day contains no carry-over from Gamma
- **AND** a repository read for 20 December returns Gamma with start 1425 and end 1440

#### Scenario: Travel across a date boundary
- **WHEN** the device zone changes while editing 20 December and the new local date is 21 December
- **THEN** the in-progress edit remains associated with the displayed 20 December day
- **AND** the user can switch to today after resolving outstanding edits without shifting earlier times or carrying Undo into the new day

#### Scenario: Edit a partially visible day
- **WHEN** a visible entry changes on a day containing unscheduled work, an early entry and a 04:45–05:15 entry
- **THEN** all three protected entries survive unchanged and each duration contributes once to applicable totals
- **AND** assigning 05:00–05:15 fails without changing the day or queue

### Requirement: Save a complete edit atomically
Every successful creation, range assignment, gap fill, move, resize, shared adjustment, detail change, immediate deletion and individual Undo or Redo step SHALL be committed locally as one transaction.
The app SHALL validate the resulting day against current stored data, preserve identities of surviving entries and reject stale or invalid changes.
A process interruption SHALL leave either the old or new complete day.

#### Scenario: Move a shared boundary successfully
- **WHEN** the user changes Alpha 09:00–10:00 and Beta 10:00–11:00 to meet at 10:15 and restarts after saving
- **THEN** the original entries occupy 09:00–10:15 and 10:15–11:00 with no gap, overlap or duplicate

#### Scenario: Roll back a partial write
- **WHEN** a storage error is injected after writing the first side of the boundary move and before writing the second
- **THEN** the displayed and reopened day both show the two original intervals meeting at 10:00
- **AND** the failed change has not replaced any earlier Undo steps

#### Scenario: Reject an outdated edit
- **WHEN** another completed edit changes a neighbour after a preview was calculated
- **THEN** the stale edit cannot overwrite that change and the timeline reloads the committed state

#### Scenario: Ignore unfinished actions
- **WHEN** the user selects a range, cancels a drag, dismisses a draft or attempts an overlap and then restarts
- **THEN** storage contains only previously committed work

#### Scenario: Save several editor fields
- **WHEN** one save changes both endpoints, project and notes and the process restarts
- **THEN** all four changes are present on the same allocation or all four original fields remain if the transaction rolled back

#### Scenario: Recover a lost acknowledgement
- **WHEN** a deletion, Undo or Redo commits but the acknowledgement fails and a subsequent read verifies the intended day
- **THEN** the app publishes the verified history transition exactly once

#### Scenario: Recover a failed Redo
- **WHEN** Redo of a shared adjustment rolls back and verification cannot read the day
- **THEN** both history controls remain disabled until the result is known
- **AND** retrying the read and confirming rollback leaves the original boundary and both stacks intact
- **AND** a successful retry commits both sides once and a restart shows the redone boundary

#### Scenario: Refresh after a conflicting write
- **WHEN** another writer changes the day before Redo can commit
- **THEN** the app preserves the newer work, refreshes the displayed day and clears incompatible history

### Requirement: Communicate storage outcomes
The app SHALL distinguish loading, saving, saved and failed states and SHALL acknowledge a save only after commit.
It SHALL prevent competing submissions while a write is pending and allow recovery without silently erasing data.

#### Scenario: Retry a failed creation
- **WHEN** saving a new range fails and the user retries after storage recovers
- **THEN** the failure is visible until addressed and exactly one allocation with the original proposed identity is saved
- **AND** discarding a known failed attempt instead leaves the previous day intact

#### Scenario: Recover from a failed read
- **WHEN** the database cannot be opened or the selected date cannot be read
- **THEN** the user can retry, editing is disabled and no sample or empty replacement data is written

#### Scenario: Resolve a write before changing days
- **WHEN** the user tries to change date while a save is pending or a failed edit awaits Retry or Discard
- **THEN** the app keeps the original date selected until the write succeeds or the failed attempt is discarded
- **AND** a retry targets only the date on which the edit began

#### Scenario: Rapid navigation cannot show stale records
- **WHEN** the user steps twice before the first date finishes loading
- **THEN** an earlier result cannot populate the later date or enable editing for it
- **AND** the selected day becomes editable only when its own records arrive

### Requirement: Limit storage to this installation
The app SHALL keep timesheet records in app-private storage, exclude them from Android cloud backup and device transfer, and communicate the absence of a remote copy.

#### Scenario: Inspect the offline build
- **WHEN** the normal app saves a timesheet
- **THEN** its storage is covered by the database exclusions and the user can see that work is saved on this device only

### Requirement: Upgrade existing project records
The app SHALL install the starter catalogue once, reusing existing normalised names, retaining existing assignments and preferences and filling missing links for matching starter projects.
The app SHALL remove only unused, unmodified original placeholders and deactivate unmodified placeholders with saved work, retaining Domestic.
The app SHALL preserve retained project UUIDs, names (subject to the catalogue alignment rules), colours, positions, allocation references and all saved allocation fields when upgrading the offline database.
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
- **THEN** the same UUID occurs once with the saved description and colour after restart

#### Scenario: Reject an obsolete assignment
- **WHEN** a stale palette action submits a new allocation after its project has become inactive
- **THEN** the allocation is rejected and the palette refreshes without changing the day

#### Scenario: Reject a stale first assignment
- **WHEN** two drafts try to assign the same unresolved project to different clients
- **THEN** the first committed client remains and the second save changes no project fields
- **AND** an attempt to clear the client also fails without changing the record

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

### Requirement: Upgrade and persist ticket relationships offline

The local store SHALL retain stable UUIDs for tickets and activity links, enforce distinct activity and ticket pairs and reject missing or cross-client references.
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
History restoration SHALL restore exact link identities while retaining current shared details.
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
- **THEN** the restored link keeps its original UUID and displays the latest title

### Requirement: Preserve existing catalogue data during alignment

The sample and durable stores SHALL enforce the same client ownership and catalogue checks against current records before committing a write.
The app SHALL preserve existing identifiers, assignments, client names, aliases, inactive status, palette order, settings, details, links, bookings and totals when opening existing data.
Legacy values outside the new limits SHALL remain readable and unrelated edits SHALL remain possible.
The upgrade SHALL uppercase project codes and ticket numbers and rebuild keys atomically, suffixing collisions in stable order within the applicable scope.
Fresh and upgraded catalogues SHALL use BA-CM (MNT) and BA_CM (ADM) for the former BA-CM (maint) and BA-CM (admin) examples.

#### Scenario: Open a populated version 6 database
- **WHEN** two DSP tickets with distinct UUIDs and existing links now share one uppercase code
- **THEN** both remain attached to their original activities after restart and the later number has a unique suffix
- **AND** saving a note on an existing activity preserves both ticket identities and all totals

#### Scenario: Reject an invalid direct write
- **WHEN** a caller bypasses the form and submits a duplicate canonical project code or an overlong new client name
- **THEN** the store rejects the write without publishing partial state

### Requirement: Upgrade project descriptions offline

The upgrade SHALL initialise descriptions as absent and preserve existing aliases privately, project identities, assignments, order, colours, active flags, tickets, activity links and totals.
Subsequent project saves SHALL leave stored legacy aliases intact.

#### Scenario: Upgrade and edit
- **WHEN** a populated version 7 installation upgrades, edits a project's description and colour and reopens offline
- **THEN** the new fields persist and the original aliases, ticket links and recorded minutes are unchanged

### Requirement: Commit standalone ticket actions safely

The store SHALL validate identity, ownership, uniqueness and current references when applying standalone ticket changes.
It SHALL serialize these actions with draft and history changes and reject stale or newly referenced deletions without partial writes.
Failures SHALL permit retry without duplicating records or altering activity history.

#### Scenario: Link before deletion commits
- **WHEN** another edit links a ticket after the list loads but before deletion commits
- **THEN** the transaction retains the ticket and its new link and the refreshed list explains the restriction

#### Scenario: Recover a creation
- **WHEN** a ticket save commits but its acknowledgement is lost and the user retries
- **THEN** one ticket with the original UUID and details is available and no activity history step was added

### Requirement: Preserve local and server identities offline

Android SHALL retain local keys independently of owner-scoped server IDs and exact revisions for mapped records.
Offline upgrade SHALL preserve existing values, relationships and operations without inventing remote identities or allocations.

#### Scenario: Upgrade a populated database

- **WHEN** a version 10 database with linked tickets, edited catalogue details and queued changes upgrades and reopens offline
- **THEN** local IDs, links, dates, durations and catalogue details survive with unknown server references and null allocated seconds
- **AND** the upgrade creates no pending work and removes none

#### Scenario: Reopen a mapped day in an isolated test database

- **WHEN** a known empty day and a populated day with nullable notes and a revision of 9007199254740993 are stored and reopened
- **THEN** the empty day remains distinguishable from an absent date
- **AND** server IDs, the exact revision and null values survive independently of display defaults
