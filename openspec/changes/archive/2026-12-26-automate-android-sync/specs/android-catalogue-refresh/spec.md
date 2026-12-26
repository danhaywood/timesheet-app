## MODIFIED Requirements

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
