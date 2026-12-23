## ADDED Requirements

### Requirement: Verify keys before conversion

Causeway and Room upgrades SHALL check confirmed starter mappings, unique codes, global normalised ticket numbers, delimiters, ownership, period keys where applicable and all dependent references before destructive changes.
They SHALL report unresolved records and preserve the source without automatic merging or suffixes.

#### Scenario: Match independent starter records
- **WHEN** Android has ECP project BA-CM (MNT) and the backend has its confirmed counterpart BA-CM (MAINT)
- **THEN** both use code BA-CM (MNT) with their existing bookings and editable names intact

#### Scenario: Stop on ambiguity
- **WHEN** two clients own variants of the same normalised number, a number contains a comma or a legacy project has two candidate codes
- **THEN** preflight identifies the conflicting records and conversion waits for explicit correction

### Requirement: Preserve historical time

Conversion SHALL preserve original activity UUIDs, owner, project, date, timing, notes, ticket details and total seconds.
It SHALL convert tags without amounts directly and preserve complete single-ticket bookings.
It SHALL split unambiguous unscheduled breakdowns into single-ticket activities only when every amount is positive, respects owner precision and their sum equals the original duration.

#### Scenario: Preserve a known breakdown
- **WHEN** an unscheduled eight-hour Seb activity has two tickets assigned two and six hours
- **THEN** two unscheduled activities retain those exact durations and numbers and one retains the original UUID
- **AND** reopening adds no further activity or time

#### Scenario: Avoid inventing time
- **WHEN** some amounts are missing, totals disagree or a timed split has no known boundaries
- **THEN** conversion stops and reports the original activity and amounts for review without removing source data

### Requirement: Recover offline work and retries

Each store SHALL upgrade atomically and retain local edits, supported history, operation IDs, original payloads, dependency order, retry state and stored receipts.
It SHALL block incompatible replays for resolution and never repurpose a submitted UUID for altered content.

#### Scenario: Recover after interruption
- **WHEN** conversion fails after copying some activities and the operator retries
- **THEN** the source remains usable after failure and the completed upgrade preserves totals, memberships and pending operation counts without reseeding

#### Scenario: Retry an accepted command
- **WHEN** an identical authorised request with an existing receipt is replayed after upgrade
- **THEN** it returns the stored result without changing time or membership
- **AND** a changed request under the same UUID fails
