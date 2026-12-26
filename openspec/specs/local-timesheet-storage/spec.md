# Local timesheet storage

## Purpose

Keep completed timesheet edits on this device and recover each day consistently after failures and restarts.
## Requirements
### Requirement: Initialise durable local records
After setup or migration the app SHALL store clients, projects and allocations offline without requiring continued connectivity or authentication.
Clients and projects SHALL use immutable codes and each allocation SHALL retain its client-generated activity UUID independent of display name, position and time.
An allocation SHALL reference an existing project and retain its description.
Local creation SHALL record ANDROID origin and retain it with the activity UUID across edits, Undo, Redo and restarts.

#### Scenario: Install the verified catalogue

- **WHEN** the user confirms a valid server catalogue with no active projects
- **THEN** Android preserves the supplied catalogue without inserting default projects or sample allocations
- **AND** local catalogue maintenance is available offline

#### Scenario: Reopen an edited entry
- **WHEN** the user has Alpha and Beta assigned to DSP and creates an Alpha entry at 09:00, extends it to 10:00, changes its project to Beta and description to Review, waits for save and restarts on the same date
- **THEN** the same allocation UUID appears once at 09:00–10:00 with description Review and the original Beta project code
- **AND** both project codes remain unchanged

#### Scenario: Reopen an intentionally empty day
- **WHEN** the only entry is deleted and the user restarts after the deletion is saved
- **THEN** the day remains empty and the projects remain available

### Requirement: Keep each interval on its recorded local date
The app SHALL create and resize timeline intervals against its displayed local calendar date with quarter-hour wall-clock endpoints within 05:00–24:00.
The app SHALL also preserve timed work outside the grid with exact duration on the recorded date.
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
- **WHEN** a visible entry changes on a day containing an early entry and a 04:45–05:15 entry
- **THEN** both protected entries survive unchanged and each duration contributes once to applicable totals
- **AND** assigning 05:00–05:15 fails without changing the day or queue

#### Scenario: Keep Android capture timed and identifiable

- **WHEN** Dan creates a local activity, edits its notes and restarts
- **THEN** the same UUID, ANDROID origin and timed interval survive
- **AND** an attempt to clear its start fails without creating a pending operation

### Requirement: Save a complete edit atomically
Every successful creation, range assignment, gap fill, move, resize, shared adjustment, detail change, immediate deletion and individual Undo or Redo step SHALL be committed locally as one transaction.
The app SHALL validate the resulting day against current stored data, preserve identities of surviving entries and reject stale or invalid changes.
Reading a stored day SHALL accept individually valid overlapping bookings with distinct UUIDs and preserve their origins, revisions, tickets and recorded times.
Manual writes SHALL recheck each pair against the current complete day and reject new or increased intersections, including with protected off-grid records.
Only Undo and Redo of retained committed states for the current history SHALL restore a prior clash through local editing.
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

#### Scenario: Reopen a replicated day

- **WHEN** a stored WEB booking from 04:45–05:30 overlaps an ANDROID booking from 05:00–06:00
- **THEN** loading the day exposes the clash without creating pending work
- **AND** correcting the visible start to 05:15 and restarting retains both UUIDs and origins, the original WEB interval and the reduced overlap

#### Scenario: Restore a committed correction

- **WHEN** the user resolves an overlap, undoes the fix and redoes it
- **THEN** the original intersection and its warning return on Undo and clear on Redo
- **AND** ticket links, origin and pending changes follow the corresponding committed states

#### Scenario: Reject an invalid transaction

- **WHEN** a stale draft or a direct save would increase a pair intersection while changing tickets
- **THEN** the transaction leaves the stored day, tickets, history and pending operations intact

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
The app SHALL keep timesheet records in app-private storage, exclude them from Android cloud backup and device transfer, and distinguish local persistence from confirmed remote delivery.

#### Scenario: Inspect the offline build
- **WHEN** the normal app saves a timesheet
- **THEN** its storage is covered by the database exclusions and the user can see that the local save succeeded without implying server delivery

#### Scenario: Inspect local persistence after sync

- **WHEN** the server has acknowledged a booking
- **THEN** Local status confirms device persistence without claiming the device holds the only copy

### Requirement: Upgrade existing project records
Android SHALL preserve pre-bootstrap installations as usable offline stores without claiming a verified baseline or inserting missing starter records.
Connection SHALL indicate that these stores have no shared baseline.
The app SHALL preserve existing names, codes, positions, assignments and settings across restarts of the current schema.

#### Scenario: Protect an existing installation

- **WHEN** an existing version 14 store upgrades with a saved binding and pending edits
- **THEN** offline working data and pending identities survive without a new baseline or automatic connection request

#### Scenario: Reopen a populated installation
- **WHEN** a version 12 installation with different project names and codes upgrades and restarts
- **THEN** codes, stored names, bookings, ticket numbers, server references and pending payloads survive without duplicate starters

### Requirement: Commit project changes atomically
The app SHALL save each project including its description and colour as one local transaction, prevent competing submissions and display only committed changes on the timeline.
A new project SHALL use its normalised code for the stored name and subsequent writes SHALL preserve existing stored names.
Legacy project names SHALL NOT reserve available codes.
A failed save SHALL preserve the draft for retry or cancellation.
A stale change SHALL never overwrite a newer project or create an assignment to a project that has become inactive.

#### Scenario: Reuse an unrelated legacy label
- **WHEN** project ONE has stored name TWO and code TWO is unused
- **THEN** creating project TWO succeeds without changing ONE and both reopen under their own codes

#### Scenario: Recover from a partial save
- **WHEN** a storage failure interrupts a project save while changing its description and colour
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
The store SHALL preserve existing records without deriving tickets from notes or changing time totals.
Removing an activity SHALL remove its links while retaining reusable tickets.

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
Fresh installations SHALL preserve supplied business codes exactly, including BA-CM (MNT) and BA_CM (ADM) when present.

#### Scenario: Reject an invalid direct write
- **WHEN** a caller bypasses the form and submits a duplicate canonical project code or an overlong new client name
- **THEN** the store rejects the write without publishing partial state

### Requirement: Upgrade project descriptions offline

The app SHALL retain project aliases privately and preserve assignments, colours, active flags, ticket membership and totals across description edits and restarts.

#### Scenario: Edit a mapped project
- **WHEN** the operator edits a mapped project's description and colour and reopens the same database offline
- **THEN** the new fields persist and the original aliases, ticket numbers and recorded minutes are unchanged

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
#### Scenario: Reopen a mapped day in an isolated test database

- **WHEN** a known empty day and a populated day with nullable notes and a revision of 9007199254740993 are stored and reopened
- **THEN** the empty day remains distinguishable from an absent date
- **AND** server IDs, the exact revision and null values survive independently of display defaults
