## ADDED Requirements

### Requirement: Typed weekly exchange

The shared Kotlin API SHALL represent all weekly records with immutable properties and expose a common JSON codec on JVM and WasmJS.
The codec SHALL preserve required nullable fields, list order, canonical identities, ticket numbers and exact integer values.
It SHALL reject unknown fields, missing fields and incompatible types without returning partial weeks.

#### Scenario: Round-trip each owner

- **WHEN** both runtimes decode and re-encode the checked-in Dan, Seb and Andi weeks
- **THEN** each result omits schema version markers, is structurally equal to its source JSON and decodes to an equal typed week
- **AND** bare "001" stays distinct from "WI#001" and null starts and amounts remain explicit

#### Scenario: Preserve precision

- **WHEN** a valid fixture carries a revision of 9007199254740993
- **THEN** both runtimes return and encode exactly that revision

#### Scenario: Reject malformed reads

- **WHEN** a response includes an unexpected `schemaVersion` field, omits a nullable ticket prefix, adds an activity archive flag or supplies a fractional duration
- **THEN** decoding identifies the invalid field or record and returns no week

### Requirement: Common weekly validation

The library SHALL check a requested owner and Monday, seven consecutive local dates, absent day rules, catalogue identities, references, compatible clients, revisions, time placement and readiness against the weekly contract.
Validation SHALL run consistently across targets without application storage, network access or hard-coded fixture identities.

#### Scenario: Reject a mismatched week

- **WHEN** the requested owner or Monday differs from the response, a date repeats or an absent day contains activities
- **THEN** validation rejects the week

#### Scenario: Reject inconsistent identities

- **WHEN** a record repeats a UUID, a project reference is unresolved, a revision is negative or a linked ticket belongs to another client
- **THEN** validation rejects the week without discarding individual records

#### Scenario: Preserve valid time and incomplete allocations

- **WHEN** Dan’s final interval ends at 86400, Andi has 1680 seconds of timed work or Seb has an unscheduled half hour with an unallocated itemised ticket
- **THEN** the respective weeks remain valid and Seb’s activity remains incomplete for export
- **AND** an overlap, midnight overflow, invalid increment or inconsistent readiness flag fails validation
