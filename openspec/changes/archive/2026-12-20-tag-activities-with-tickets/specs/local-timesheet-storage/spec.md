## ADDED Requirements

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

#### Scenario: Race a client change or duplicate creation
- **WHEN** the project changes client or another writer creates the same client and number before Save
- **THEN** the stale draft cannot create a cross-client link or duplicate ticket
- **AND** the user can correct the draft against the refreshed catalogue

#### Scenario: Keep shared details current
- **WHEN** a ticket title changes after a link is removed and Undo restores that link
- **THEN** the restored link keeps its original UUID and displays the latest title
