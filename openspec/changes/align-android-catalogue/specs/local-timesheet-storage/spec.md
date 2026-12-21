## MODIFIED Requirements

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

#### Scenario: Reject a stale first assignment
- **WHEN** two drafts try to assign the same unresolved project to different clients
- **THEN** the first committed client remains and the second save changes no project fields or aliases
- **AND** an attempt to clear the client also fails without changing the record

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

## ADDED Requirements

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
