# Local timesheet storage

## Purpose

Keep completed timesheet edits on this device and recover each day consistently after failures and restarts.
## Requirements
### Requirement: Initialise durable local records
The app SHALL store projects and allocations on the device without requiring network access, an account or a backend.
Each project and allocation SHALL have a stable client-generated UUID independent of display name, position and time.
An allocation SHALL reference an existing project and retain its description.

#### Scenario: Start offline on a fresh install or upgrade from the prototype
- **WHEN** the user opens the normal app with no prior database in airplane mode
- **THEN** Alpha, Beta, Gamma, Delta, Admin and Domestic appear once in their original order and colours
- **AND** today contains no sample allocations

#### Scenario: Reopen an edited entry
- **WHEN** the user creates Alpha at 09:00, extends it to 10:00, changes its project to Beta and description to Review, waits for save and restarts on the same date
- **THEN** the same allocation UUID appears once at 09:00–10:00 with description Review and the original Beta project UUID
- **AND** all six project UUIDs remain unchanged

#### Scenario: Reopen an intentionally empty day
- **WHEN** the only entry is deleted and the user restarts after the deletion is saved
- **THEN** the day remains empty and the projects remain available

### Requirement: Keep each interval on its recorded local date
The app SHALL store each interval against its displayed local calendar date with quarter-hour wall-clock endpoints within 05:00–24:00.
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

### Requirement: Save a complete edit atomically
Every successful creation, range assignment, gap fill, move, resize, shared adjustment, detail change, confirmed deletion and Undo SHALL be committed locally as one transaction.
The app SHALL validate the resulting day against current stored data, preserve identities of surviving entries and reject stale or invalid changes.
A process interruption SHALL leave either the old or new complete day.

#### Scenario: Move a shared boundary successfully
- **WHEN** the user changes Alpha 09:00–10:00 and Beta 10:00–11:00 to meet at 10:15 and restarts after saving
- **THEN** the original entries occupy 09:00–10:15 and 10:15–11:00 with no gap, overlap or duplicate

#### Scenario: Roll back a partial write
- **WHEN** a storage error is injected after writing the first side of the boundary move and before writing the second
- **THEN** the displayed and reopened day both show the two original intervals meeting at 10:00
- **AND** the failed change has not replaced the prior undo opportunity

#### Scenario: Reject an outdated edit
- **WHEN** another completed edit changes a neighbour after a preview was calculated
- **THEN** the stale edit cannot overwrite that change and the timeline reloads the committed state

#### Scenario: Ignore unfinished actions
- **WHEN** the user selects a range, cancels a drag, dismisses a draft or attempts an overlap and then restarts
- **THEN** storage contains only previously committed work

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
