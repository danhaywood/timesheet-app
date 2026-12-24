## ADDED Requirements

### Requirement: Catalogue dataset continuity

The contract SHALL distinguish the configured origin, authenticated owner, persistent dataset UUID and restore UUID.
An existing or fresh database SHALL receive both database identifiers once and keep them across normal operation.
Supported backup recovery SHALL preserve the dataset UUID and rotate the restore UUID before reopening writes.
Executable examples SHALL demonstrate refusal of automatic uploads and reconciliation on unverified continuity while preserving baselines, pending operations and local work.

#### Scenario: Associate an existing first-launch baseline

- **WHEN** a phone has a saved owner and baseline without dataset identity
- **THEN** first association requires matching origin and owner, a complete comparison and explicit confirmation
- **AND** a missing or changed reference remains unresolved until reviewed and no upload occurs during association

#### Scenario: Replace the database at the same address

- **WHEN** a new store serves the same address and login with a different dataset UUID
- **THEN** the old command fails before receipt access and the consumer requires explicit recovery even if all business keys match

#### Scenario: Restore an older snapshot

- **WHEN** a backup is restored with the same dataset and owner but older receipts and revisions
- **THEN** a changed restore UUID prevents replay of old commands even if revisions subsequently catch up
- **AND** recovery requires a fresh comparison without acknowledging uncertain operations or discarding local edits

### Requirement: Reviewed catalogue exchange

The contract SHALL publish the schema, approved operations and executable request and response examples for catalogue reads and writes.
Shared Kotlin consumers SHALL validate full results and only acknowledge a complete accepted receipt matching the submitted identity, operation and target.

#### Scenario: Preserve existing clients

- **WHEN** the new backend runs the approved MyWeek and TypedWeek fixtures
- **THEN** their existing documents and responses remain valid without requiring catalogue writes or dataset arguments

#### Scenario: Reject an incomplete download

- **WHEN** the response contains GraphQL errors, incomplete scope, duplicate live keys, invalid revisions or broken references
- **THEN** the decoder exposes no applicable snapshot and an absent record alone never confirms deletion

#### Scenario: Handle ambiguous delivery

- **WHEN** a response is lost, partial, mismatched, rejected or superseded by a newer baseline
- **THEN** a matching download alone cannot retire an operation and a delayed receipt cannot regress the baseline
- **AND** retry of uncertain delivery with unchanged continuity reuses the frozen command and operation UUID
