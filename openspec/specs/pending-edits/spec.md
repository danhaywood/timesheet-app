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
- **AND** repeat catalogue sync neither resends the ticket nor sends or acknowledges the booking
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
