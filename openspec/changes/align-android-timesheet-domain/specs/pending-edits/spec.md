## ADDED Requirements

### Requirement: Preserve pending snapshots across alignment

Android SHALL read legacy operations without rewriting dispatched or conflicted payloads and SHALL retain complete affected values in new pending snapshots and history.

#### Scenario: Resume a legacy queue

- **WHEN** waiting, dispatched and conflicted operations survive an offline upgrade
- **THEN** IDs, order, dependencies, retry state and replay protections remain intact
- **AND** equivalent unsent inverse edits still cancel while a dispatched operation remains immutable

#### Scenario: Reverse and restore an enriched edit

- **WHEN** a user edits notes on a linked activity and performs Undo and Redo
- **THEN** the notes reverse and return without losing link identities, amounts, server references or unrelated hidden work
- **AND** failure to persist the operation rolls back the corresponding day change
