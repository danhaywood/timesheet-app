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
Only a matching complete simulated acknowledgement SHALL clear dispatched work and unresolved conflicts SHALL remain counted.

#### Scenario: Retry and resolve
- **WHEN** a boundary and a deletion survive restart and the first acknowledgement arrives twice
- **THEN** one edit remains through a simulated conflict until its replacement is dispatched and acknowledged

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
