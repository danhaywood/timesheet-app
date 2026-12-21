## ADDED Requirements

### Requirement: Versioned weekly exchange

The contract SHALL provide a machine-checkable v2 week schema, executable examples and a mapping across Android, Causeway, connected Compose Web and v1.
Each week SHALL carry one authorised owner, booking rules, scoped catalogue and seven consecutive local dates from Monday with stable UUIDs and independent revisions for persisted records.
The contract SHALL retain v1 day examples and distinguish unknown versions from valid empty data.

#### Scenario: Read a sparse mobile week

- **WHEN** a Dan fixture contains one persisted day, six absent days and another owner has work in the same period
- **THEN** only Dan’s authorised data appears and the six absent dates have null IDs, zero revisions and empty activity lists
- **AND** all references resolve without creating records or exposing an activity archive flag

#### Scenario: Reject incompatible inputs

- **WHEN** a week declares an unsupported schema version, duplicates a date or references an unknown project
- **THEN** contract checks reject it without silently dropping data or interpreting it as v1

### Requirement: Exact weekly time values

The v2 contract SHALL use integer local start seconds, positive duration seconds and nullable allocated seconds, preserving owner increments, unscheduled work, link identities and export readiness.
It SHALL reject overlapping timed bookings and invalid boundaries independently of export readiness.

#### Scenario: Convert a v1 day for Dan

- **WHEN** a v1 day includes a 23:45 booking of 0.25 hours and an unscheduled booking of 0.75 hours
- **THEN** the first starts at 85500 and ends at 86400 and the second retains a null start and 2700 seconds
- **AND** converting back preserves the original time values, notes, link IDs and amounts

#### Scenario: Preserve other owners in separate web fixtures

- **WHEN** Andi books 09:01–09:29 and Seb records an unscheduled half hour in their respective weeks
- **THEN** Andi’s activity starts at 32460 and lasts 1680 seconds and Seb’s has a null start and lasts 1800 seconds
- **AND** the same duration of 1680 seconds is rejected for Dan

### Requirement: Complete weekly catalogue

The v2 contract SHALL represent clients independently of projects, including totals preference, ticket policy and nullable prefix.
It SHALL preserve permanent project ownership, RGB colour, palette position, active state, ordered aliases and nullable description.
It SHALL keep ticket summary and description separate from notes and canonicalise ticket identity within a client by trimming and locale-independent uppercasing.

#### Scenario: Retain unused and retired records

- **WHEN** a client has no projects and a retired project on another client has aliases and a description
- **THEN** both clients survive the exchange and the retired project retains its settings and historical bookings

#### Scenario: Distinguish complete numbers from shorthand

- **WHEN** a DSP response includes "001" and "WI#001" and the user enters " wi#001 "
- **THEN** the two wire numbers remain distinct and the input resolves to "WI#001" without a second prefix
- **AND** matching numbers on another client remain independent

### Requirement: Identity preservation during corrections

The contract SHALL demonstrate atomic project corrections and link transfers, distinguish omitted fields from explicit clearing and protect tickets referenced outside the displayed week.

#### Scenario: Correct a project without recreating a booking

- **WHEN** Dan changes an activity to another active project of the same client and omits ticket changes
- **THEN** its UUID, ticket link UUIDs and amounts survive and the day revision advances once
- **AND** a correction retaining incompatible cross-client links fails without changing the day

#### Scenario: Preserve or clear a breakdown explicitly

- **WHEN** a notes edit clears notes with explicit null and omits membership on an hour split into 2700 and 900 seconds
- **THEN** both allocations survive and moving a link within the same day preserves its UUID and seconds
- **AND** explicit empty membership clears the remaining links on the source and updates readiness without deleting time

#### Scenario: Protect references beyond a week

- **WHEN** a ticket appears unused in the week but another day references it or a local draft or undo history protects it
- **THEN** the applicable server or local check prevents deletion and preserves the reference
