## MODIFIED Requirements

### Requirement: Request an authorised catalogue from Local

Android SHALL offer **Sync** in Local overflow on the working timeline and require an established installation baseline and matching verified connection before downloading.
It SHALL fetch one complete authorised catalogue on each manual pass through MyCatalogue with empty variables and SHALL keep catalogue delivery independently authorised.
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
