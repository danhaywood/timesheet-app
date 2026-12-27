# Android catalogue refresh

## Purpose

Refresh the authorised catalogue from Local while protecting offline edits and existing bookings.
## Requirements
### Requirement: Request an authorised catalogue from Local

Android SHALL offer **Sync** in Local overflow on the working timeline and require an established installation baseline and matching verified connection before downloading.
It SHALL fetch one complete authorised catalogue on each manual or automatic pass through MyCatalogue with empty variables and SHALL keep catalogue delivery independently authorised.
Only the separate verified activity exchange within Sync SHALL import or upload bookings.
Server week refresh SHALL remain read-only.

An installation awaiting association SHALL route the response to review before applying any catalogue changes.

#### Scenario: Request a refresh safely

- **WHEN** Dan requests Sync twice while the first request is running and rotates the phone
- **THEN** one sync runs with accessible progress and the existing save state and pending count remain visible
- **AND** selection, unfinished edits and write recovery cannot be displaced by refresh

#### Scenario: No usable connection or baseline

- **WHEN** Dan requests Sync while disconnected or using a migrated store without a shared baseline
- **THEN** the app explains the missing prerequisite and offers Connection when appropriate
- **AND** no import, reset or automatic setup occurs and offline editing remains available

#### Scenario: Join a scheduled pass

- **WHEN** Dan selects Sync while automatic sync is running
- **THEN** the manual request joins the same exchange and can inspect its result
- **AND** the automatic trigger alone opens no result dialog

### Requirement: Apply clean records by stable identity

Android SHALL verify dataset continuity and record generations, match client and project codes and normalised ticket numbers, preserve existing local IDs and permanent ownership and apply accepted changes with their references and baseline in one transaction.
It SHALL advance verified generations and retain deletion evidence atomically with accepted changes.
It SHALL preserve ordered aliases, nullable fields, visibility, stored catalogue positions and exact server revisions.

#### Scenario: Download a new unused project twice

- **WHEN** a refresh returns a new excluded client, its unused project with aliases and two tickets numbered 001 and WI#001 while the independent Server preview contains bookings
- **THEN** all new catalogue records are linked once to the correct local identities without importing bookings, day references or queue entries
- **AND** repeating the same refresh produces no durable changes

#### Scenario: Retire and restore a project

- **WHEN** the web retires TDA1 and later restores it and Dan refreshes after each change
- **THEN** the palette hides and restores the same project in its local favourites-first alphabetical order
- **AND** the supplied catalogue position and the local favourite flag are both preserved
- **AND** historical allocations, ticket links and recorded time survive both refreshes

#### Scenario: Receive a position or colour change
- **WHEN** the server changes the colour and position of a starred project and Android syncs
- **THEN** the stored catalogue reflects the changes and the project keeps its local star and code-based place among favourites
- **AND** a repeat sync sends no preference changes

#### Scenario: Replace a favourite
- **WHEN** a verified deletion removes an unused favourite and a different project arrives with the same display name
- **THEN** the removed favourite disappears and the new identity starts unstarred

### Requirement: Defer reconciliation for protected records

Android SHALL defer unsafe changes to protected records and preserve reserved keys, unresolved local intent, references and the original comparison baseline until safe reconciliation.
It SHALL preserve unresolved operation IDs, ordering and payloads and keep dispatched commands immutable.
It SHALL defer ambiguous dependencies and keep omitted agreed records unresolved without matching deletion evidence.

#### Scenario: Independent fields change on both sides

- **WHEN** Dan changes TDA1's colour offline and the web changes its description and adds an unrelated project
- **THEN** sync imports the unrelated project and combines the phone colour with the web description
- **AND** without write permission the colour remains pending and restart or a matching download cannot acknowledge a dispatched command

#### Scenario: Protect edits made during download

- **WHEN** a local ticket edit commits after the request starts and before the response is applied
- **THEN** sync rechecks the latest committed ticket and protects any newer pending operation
- **AND** an active unsaved editor remains intact

#### Scenario: Distinguish absence from deletion

- **WHEN** a previously agreed project disappears from the response, a locally deleted client has ambiguous server identity or a new remote client collides with a local creation
- **THEN** sync keeps the missing project, holds the ambiguous deletion and defers the collision and any dependent insertions that require the ambiguous client
- **AND** unrelated eligible updates can proceed

### Requirement: Explain results and recover without partial changes

Android SHALL distinguish catalogue and activity outcomes in one summary and report uploads, downloads, merges, web corrections and unresolved records separately from the logical pending count.
Routine success SHALL give brief feedback without a preview or confirmation.
Blocked work, corrections and partial failures SHALL offer accessible details by record and reason.
Android SHALL preserve local work and allow explicit retry after failure.

#### Scenario: Inspect a partial result

- **WHEN** one unused project downloads, another uploads and a third is missing without deletion evidence
- **THEN** the result reports one download, one upload and one deferral with the deferred project code and reason available
- **AND** a clean repeat with no differences or deferrals reports that the catalogue is up to date without implying that unresolved bookings have synced

#### Scenario: Reject an unsafe response

- **WHEN** connectivity, TLS, authorisation or validation fails, the owner or connection changes, a revision regresses, equal revisions disagree or permanent ownership changes
- **THEN** no catalogue rows, references, baseline values or pending operations change from that response
- **AND** an invalidated response cannot commit after reconnection to the same address

#### Scenario: Recover from a failed transaction

- **WHEN** a write fails after some accepted rows have been written
- **THEN** all writes in the failed local transaction roll back and the prior catalogue remains usable offline
- **AND** a successful retry preserves the selected date, zoom, scroll position and independent Server preview

#### Scenario: Recover after partial delivery

- **WHEN** a ticket is acknowledged before connectivity fails on another command
- **THEN** the summary distinguishes confirmed work from remaining or uncertain work and offers retry
- **AND** restarting the app preserves the accepted ticket and the pending command
