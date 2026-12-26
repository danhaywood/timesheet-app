# Pending edits

## Purpose

Keep Android edits durable and visible until acknowledged while preserving logical saves across retries and history changes.
## Requirements
### Requirement: Atomic local operations
Android SHALL persist each successful logical edit with its effects, operation UUID, ordered dependencies and affected values, including deletions, catalogue codes and details, ticket numbers and activity membership.
Existing records, drafts, failed writes and duplicate retries SHALL create no operations.

#### Scenario: Save offline
- **WHEN** a boundary moves and a tagged activity is saved on another date
- **THEN** two ordered operations survive restart with both sides of the boundary together and the activity and tags together

#### Scenario: Edit catalogue
- **WHEN** a client, its project and a standalone ticket are saved
- **THEN** their operations retain client references, project colour and description and ticket identity in save order

### Requirement: Reversible pending work
Android SHALL coalesce consecutive compatible unsent replacements, cancel inverse changes and preserve dispatched operations through Undo and Redo.

#### Scenario: Undo and redo
- **WHEN** repeated unsent changes to one entry are undone to baseline and then redone
- **THEN** the operation disappears at baseline and returns with the redone values

#### Scenario: Undo after dispatch
- **WHEN** a dispatched edit is undone
- **THEN** a separate compensation waits behind its immutable original

### Requirement: Pending feedback and simulated delivery
Android SHALL show an accessible count across dates separately from local save status without implying connectivity.
Only a matching complete acknowledgement SHALL count as delivery in the corresponding real or simulated exchange.
Android SHALL count a logical edit once until every part is acknowledged or explicitly resolved and keep unresolved edits pending across restart.
Android SHALL isolate simulated receipts and preserve legacy uncertain work without treating it as authorised for dispatch.

#### Scenario: Retry and resolve
- **WHEN** a boundary and a deletion survive restart and the first acknowledgement arrives twice
- **THEN** one edit remains through a simulated conflict until its replacement is dispatched and acknowledged

#### Scenario: Deliver part of a mixed edit

- **WHEN** a single save creates a ticket and assigns it to a booking and the ticket command succeeds
- **THEN** its accepted generation and revision survive restart and the booking remains pending under the original logical edit
- **AND** the catalogue phase never resends the ticket and only the activity phase can deliver the booking
- **AND** independent catalogue work can proceed past the pending booking

#### Scenario: Separate exceptions from pending work

- **WHEN** BA-M-ESTUIX is absent without a deletion marker and there are no queued edits
- **THEN** the result shows one unresolved project and the Local pending count remains zero

### Requirement: Preserve pending snapshots across alignment

Android SHALL read current operations without rewriting dispatched or conflicted payloads and SHALL retain complete affected values in new pending snapshots and history.

#### Scenario: Resume a saved queue

- **WHEN** waiting, dispatched and conflicted operations survive an offline restart
- **THEN** IDs, order, dependencies, retry state and replay protections remain intact
- **AND** equivalent unsent inverse edits still cancel while a dispatched operation remains immutable

#### Scenario: Reverse and restore an enriched edit

- **WHEN** a user edits notes on a linked activity and performs Undo and Redo
- **THEN** the notes reverse and return without losing ticket numbers, activity identities, revisions, server references or unrelated hidden work
- **AND** failure to persist the operation rolls back the corresponding day change

### Requirement: Extend catalogue delivery to activity parts

Android SHALL use the existing logical pending count, isolation and receipt rules for activity commands.
A recorded resolution SHALL retire only its superseded work and unresolved conflicts SHALL remain counted.

#### Scenario: Upgrade with a partly delivered save

- **WHEN** the 24d.1d.2 delivery tracker already holds a completed ticket command and an outstanding booking under one logical edit at upgrade
- **THEN** activity delivery reuses that tracker and logical identity and sends only the outstanding booking against the verified ticket generation
- **AND** the count falls from one to zero only after every part is acknowledged or explicitly resolved

#### Scenario: Mixed catalogue and activity save

- **WHEN** an offline save creates a ticket and assigns it to an activity and only the ticket delivery succeeds before restart
- **THEN** the logical edit remains counted once and resumes the outstanding activity delivery without creating another ticket

#### Scenario: Undo while waiting for a reply

- **WHEN** a dispatched activity edit is undone and its original receipt arrives twice
- **THEN** the dependent compensation remains pending once and the newer local values survive

#### Scenario: Isolate delivery channels

- **WHEN** a simulated acknowledgement or a matching download arrives for a real outstanding activity operation
- **THEN** neither event retires the operation

### Requirement: Review outstanding work after automatic sync

Android SHALL retain attempted values and reasons for held edits across restarts.
Outstanding work SHALL distinguish waiting saves, actionable blocks and catalogue discrepancies across dates without counting retries, web corrections or reporting warnings as pending edits.

#### Scenario: Missing project affects one booking

- **WHEN** BA-M-ESTUIX is missing without deletion evidence and no booking depends on it
- **THEN** the project remains inspectable with zero pending edits and no timeline alert
- **WHEN** Dan books time against it and saves a booking against an available project on another day
- **THEN** the independent booking can upload and the blocked booking remains counted once
- **AND** after restart Dan can inspect its date, time, project, attempted values and reason and open the relevant editor

#### Scenario: Correct a blocked booking

- **WHEN** Dan selects a compatible verified project in the blocked booking editor and saves
- **THEN** Android preserves the prior attempt and submits any replacement with a fresh operation UUID and current preconditions
- **AND** only that booking changes project and no catalogue identity or historical reference is reassociated
- **AND** completion clears the superseded work without clearing unrelated warnings

#### Scenario: Avoid futile retries

- **WHEN** the server definitively rejects an invalid edit and subsequent passes see unchanged inputs and dependencies
- **THEN** the reason remains visible without repeated submission and unrelated eligible work proceeds
- **AND** a changed dependency or corrected input permits fresh comparison while an uncertain receipt still requires exact replay

#### Scenario: Keep reporting separate

- **WHEN** two distinct overlapping bookings have been acknowledged
- **THEN** the reporting warning remains inspectable with zero pending operations and does not schedule another upload
