# Android catalogue refresh

## Purpose

Refresh the authorised catalogue from Local while protecting offline edits and existing bookings.

## Requirements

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

### Requirement: Defer reconciliation for protected records

Android SHALL preserve entire locally changed records, reserved keys, pending targets and their original comparison baseline and references until reconciliation.
It SHALL keep pending operation IDs, order, delivery states and payloads unchanged.
It SHALL defer ambiguous dependencies and keep omitted agreed records unresolved.

#### Scenario: Independent fields change on both sides

- **WHEN** Dan changes TDA1's colour offline and the web changes its description and adds an unrelated project
- **THEN** refresh imports the unrelated project and preserves TDA1's local colour, original description and agreed revision
- **AND** repeated refresh and restart preserve the same pending operation even if the server later matches the local values

#### Scenario: Protect edits made during download

- **WHEN** a local ticket edit commits after the request starts and before the response is applied
- **THEN** refresh protects the latest committed ticket and its pending operation
- **AND** an active unsaved editor remains intact

#### Scenario: Distinguish absence from deletion

- **WHEN** a previously agreed project disappears from the response, a locally deleted client reappears or a new remote client collides with a local creation
- **THEN** refresh keeps the missing project, respects the local deletion and defers the collision and any dependent insertions that require the ambiguous client
- **AND** unrelated eligible updates can proceed

### Requirement: Explain results and recover without partial changes

Android SHALL report additions, updates, preserved edits and unresolved records separately from the pending operation count.
It SHALL preserve local work and allow explicit retry after failure.

#### Scenario: Inspect a partial result

- **WHEN** one project is added, another updated and a third has competing changes
- **THEN** the result reports one addition, one update and one deferral with the deferred project code and reason available
- **AND** a clean repeat with no differences or deferrals reports that the catalogue is up to date

#### Scenario: Reject an unsafe response

- **WHEN** connectivity, TLS, authorisation or validation fails, the owner or connection changes, a revision regresses, equal revisions disagree or permanent ownership changes
- **THEN** no catalogue rows, references, baseline values or pending operations change from that response
- **AND** an invalidated response cannot commit after reconnection to the same address

#### Scenario: Recover from a failed transaction

- **WHEN** a write fails after some accepted rows have been written
- **THEN** all refresh writes roll back and the prior catalogue remains usable offline
- **AND** a successful retry preserves the selected date, zoom, scroll position and independent Server preview
