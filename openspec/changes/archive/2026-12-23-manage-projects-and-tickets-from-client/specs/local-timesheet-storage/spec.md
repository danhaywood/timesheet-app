## MODIFIED Requirements

### Requirement: Upgrade existing project records
The app SHALL install the starter catalogue once by confirmed codes, retaining assignments and preferences and filling missing links for confirmed starter projects.
The app SHALL preserve existing names, codes, positions, assignments and settings across restarts of the current schema.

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
