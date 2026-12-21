## MODIFIED Requirements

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

## ADDED Requirements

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
