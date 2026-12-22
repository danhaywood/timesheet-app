## ADDED Requirements

### Requirement: Authorised mobile scope

The contract SHALL provide executable examples of authorised exchanges for Dan’s saved activities and reference data.
It SHALL preserve local dates, quarter-hour timed boundaries, exact booked hours and nullable start times.
It SHALL exclude other owners’ bookings and uncommitted proposals.

#### Scenario: A day contains multiple types of bookings

- **WHEN** Dan changes notes on a 23:45 booking of 0.25 hours while his day also contains unscheduled work and Seb has time on the same date
- **THEN** the booking ends at 24:00 on the original date and the unscheduled work remains unchanged
- **AND** mobile can neither read nor modify Seb’s booking

### Requirement: Canonical weekly exchange

The contract SHALL provide one machine-checkable week schema, executable examples and a mapping across Android, Causeway and connected Compose Web.
Each week SHALL carry one authorised owner, booking rules, scoped catalogue and seven consecutive local dates from Monday with stable UUIDs and independent revisions for persisted records.
The contract SHALL use the same weekly representation for both clients, omit schema version fields and represent days within weeks.

#### Scenario: Read a sparse mobile week

- **WHEN** a Dan fixture contains one persisted day, six absent days and another owner has work in the same period
- **THEN** only Dan’s authorised data appears and the six absent dates have null IDs, zero revisions and empty activity lists
- **AND** all references resolve without creating records or exposing an activity archive flag

#### Scenario: Reject incompatible inputs

- **WHEN** a week includes a schema version field, duplicates a date or references an unknown project
- **THEN** contract checks reject it without silently dropping data

### Requirement: Reviewed generation inputs

The contract SHALL publish the application GraphQlSource schema, one named typed week query and reproducible HTTP request and response examples separately from the experimental viewer snapshots.
The Maven checks SHALL detect unintended schema, operation and response drift without requiring Apollo or a running client.

#### Scenario: Rebuild from persisted examples

- **WHEN** the application integration tests export the schema and exercise the approved operation for Dan, Seb and Andi
- **THEN** each saved request is accepted and its response matches the corresponding canonical week after unwrapping GraphQL data and mapping ordered alias rows to values
- **AND** the export excludes trial-only services and can be used for offline client generation

#### Scenario: Detect an incompatible change

- **WHEN** a selected field changes type or optionality, a request changes its selections or a response loses a required value
- **THEN** verification fails and the documented refresh procedure permits inspection before replacing snapshots

## MODIFIED Requirements

### Requirement: Exact weekly time values

The contract SHALL use integer local start seconds, positive duration seconds and nullable allocated seconds, preserving owner increments, unscheduled work, link identities and export readiness.
It SHALL reject overlapping timed bookings and invalid boundaries independently of export readiness.

#### Scenario: Preserve Dan’s weekly bookings

- **WHEN** Dan’s week includes a 23:45 booking of 0.25 hours and an unscheduled booking of 0.75 hours
- **THEN** the first starts at 85500 and ends at 86400 and the second retains a null start and 2700 seconds
- **AND** a weekly JSON round trip preserves the original time values, notes, link IDs and amounts

#### Scenario: Preserve other owners in separate web fixtures

- **WHEN** Andi books 09:01–09:29 and Seb records an unscheduled half hour in their respective weeks
- **THEN** Andi’s activity starts at 32460 and lasts 1680 seconds and Seb’s has a null start and lasts 1800 seconds
- **AND** the same duration of 1680 seconds is rejected for Dan

### Requirement: Complete weekly catalogue

The contract SHALL represent clients independently of projects, including totals preference, ticket policy and nullable prefix.
It SHALL preserve permanent project ownership, RGB colour, palette position, active state, ordered aliases and nullable description.
It SHALL keep ticket summary and description separate from notes and canonicalise ticket identity within a client by trimming and locale-independent uppercasing.

#### Scenario: Retain unused and retired records

- **WHEN** a client has no projects and a retired project on another client has aliases and a description
- **THEN** both clients survive the exchange and the retired project retains its settings and historical bookings

#### Scenario: Distinguish complete numbers from shorthand

- **WHEN** a DSP response includes "001" and "WI#001" and the user enters " wi#001 "
- **THEN** the two wire numbers remain distinct and the input resolves to "WI#001" without a second prefix
- **AND** matching numbers on another client remain independent

## REMOVED Requirements

### Requirement: Versioned mobile scope

**Reason**: Authorised mobile scope retains the access rules independently of format versioning.
**Migration**: Use the canonical weekly fixtures for Dan and keep server-side owner restrictions.

### Requirement: Versioned weekly exchange

**Reason**: No deployed client requires a separate day exchange or a schema version marker.
**Migration**: Use the canonical weekly exchange directly and preserve persisted record revisions.
