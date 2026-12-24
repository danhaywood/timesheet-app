# Mobile catalogue sync

## Purpose

Define how a phone reads the shared catalogue, submits conditional changes and retries safely after a lost reply.

## Requirements

### Requirement: Complete catalogue snapshot

MyCatalogue SHALL return a consistent, explicitly complete ALL_CATALOGUE snapshot for the authenticated owner with owner, dataset and restore UUIDs, write permission, every agreed catalogue field, revision, generation and deletion marker.
It SHALL exclude activities, other owners, receipts and browser credentials.
Every server path deleting a catalogue row SHALL record its business key, kind, removed generation and applicable parent in the same transaction.

#### Scenario: Read a shared catalogue without selecting a week

- **WHEN** Dan requests the catalogue while an operator edits DSP
- **THEN** the response reflects one committed state including unused clients, Home, inactive projects, ordered aliases and complete ticket numbers and details
- **AND** it includes no owner’s bookings and creates no records

#### Scenario: Distinguish a recreated key

- **WHEN** Wicket deletes an unused ticket and recreates the same number
- **THEN** the old generation is explicitly deleted and the new generation is distinct even if both revisions are zero
- **AND** a delayed change to the old ticket cannot modify the replacement

### Requirement: Conditional catalogue commands

The server SHALL validate one explicit create, update or delete per command against the authenticated owner, dataset, restore state and independent record and dependency preconditions.
It SHALL enforce immutable client and project codes, globally unique normalised full ticket numbers, permanent client ownership and existing domain constraints.
It SHALL reject cascading deletion and preserve all activities, historical references and periods.

#### Scenario: Establish dependencies in order

- **WHEN** a phone creates a client, then a project and ticket against its accepted generation and revision
- **THEN** each accepted command returns its own operation UUID, key, generation and resulting revision and the next snapshot includes the changes
- **AND** missing or stale parent references, duplicate creates and conflicting ownership cannot overwrite existing records

#### Scenario: Protect concurrent edits and explicit clearing

- **WHEN** a phone sends a complete update including a nullable description cleared to null and ordered aliases
- **THEN** matching versions permit the edit and return the resulting revision
- **AND** an intervening web change causes a conflict without replacing web values or partially applying the command

#### Scenario: Guard deletion across owners and dates

- **WHEN** Dan tries to remove a ticket used by Seb outside the displayed week, a project with bookings or a client with dependent records
- **THEN** deletion fails without disclosing private references or deleting any dependent data
- **AND** deactivating a project leaves history and ownership intact

#### Scenario: Delete and deliberately reuse an unused key

- **WHEN** an unused record is deleted with current preconditions
- **THEN** the receipt and snapshot identify the removed generation
- **AND** a later create must acknowledge the latest deletion for that key before receiving a fresh generation

### Requirement: Durable catalogue receipts

The server SHALL commit each accepted change and its receipt atomically and freeze deterministic conflicts and domain rejections.
Within the authorised dataset and owner it SHALL compare the canonical command for a repeated operation UUID before evaluating mutable revisions.
It SHALL reject a different command under that UUID without replacing the original outcome.

#### Scenario: Lose a reply and retry after restart

- **WHEN** an accepted change loses its reply and is retried after a restart and a later web edit
- **THEN** the original outcome is returned without another write or revision advance and the later edit survives

#### Scenario: Race two deliveries

- **WHEN** two identical requests arrive together
- **THEN** at most one catalogue change commits and both successful deliveries return the same receipt
- **AND** failure before commit leaves neither a partial edit nor a success receipt

#### Scenario: Correct a rejected operation

- **WHEN** the same operation is replayed after the underlying conflict disappears
- **THEN** its original conflict is returned and a corrected command requires a new UUID
