## MODIFIED Requirements

### Requirement: Authorised mobile scope

The contract SHALL provide executable examples of authorised exchanges for Dan’s saved activities and reference data.
It SHALL preserve local dates, quarter-hour timed boundaries, exact booked hours and required start times for Dan.
It SHALL exclude other owners’ bookings and uncommitted proposals.

#### Scenario: A day contains multiple types of bookings

- **WHEN** Dan changes notes on a 23:45 booking of 0.25 hours while Seb has duration-only work on the same date
- **THEN** the booking ends at 24:00 on the original date and Seb’s duration remains unchanged
- **AND** mobile can neither read nor modify Seb’s booking

### Requirement: Atomic day edits

The contract SHALL guard the owner’s whole working day by revision, validate every resulting interval and apply compatible stale edits only when affected inputs remain unchanged.
It SHALL distinguish incompatible edits to the same data from different activities with intersecting times.
Distinct replicated UUIDs SHALL survive a time clash without a delivery conflict.

#### Scenario: Different IDs overlap

- **WHEN** mobile creates TDA1 at 10:00–11:00 and web independently creates TDA2 at 10:30–11:30
- **THEN** replication preserves both UUIDs, origins and intervals and reports a 30-minute overlap
- **AND** correcting TDA2 to 11:00–11:30 clears the overlap

#### Scenario: Independent changes on one day

- **WHEN** the web edits morning notes and the phone moves an unrelated afternoon boundary with unchanged inputs
- **THEN** both changes survive and both sides of the boundary commit together

#### Scenario: Delete versus edit

- **WHEN** an offline deletion encounters a newer web edit to the same activity
- **THEN** the deletion remains unresolved until explicitly discarded or confirmed against current data
- **AND** an accepted deletion propagates as a deletion without changing project status

### Requirement: Canonical weekly exchange

The contract SHALL provide one machine-checkable week schema, executable examples and a mapping across Android, Causeway and connected Compose Web.
Each week SHALL carry one authorised owner with a required recordsTimes boolean, booking rules, scoped catalogue and seven consecutive local dates from Monday with independent revisions for persisted records.
Days SHALL use owner and local date with an explicit persisted flag, and activities SHALL carry UUIDs, immutable origin values from ANDROID, WEB or IMPORT, project codes and ordered lists of distinct compatible ticket numbers.
The contract SHALL use the same weekly representation for both clients, omit schema version fields and represent days within weeks.

#### Scenario: Read a sparse mobile week

- **WHEN** a Dan fixture contains one persisted day, six absent days and another owner has work in the same period
- **THEN** only Dan’s authorised data appears and the six absent dates have persisted false, zero revisions and empty activity lists
- **AND** all references resolve without creating records or exposing an activity archive flag

#### Scenario: Reject incompatible inputs

- **WHEN** a week includes a schema version field, duplicates a date or references an unknown project
- **THEN** contract checks reject it without silently dropping data

### Requirement: Exact weekly time values

The contract SHALL use integer local start seconds when scheduled and positive duration seconds, preserving owner increments, duration-only work, ticket numbers and ticket readiness.
DSP ticket readiness SHALL require exactly one ticket and the activity SHALL contribute its duration once for any ticket count.
A start SHALL be present exactly when recordsTimes is true.
The exchange SHALL preserve overlapping intervals and reject invalid boundaries independently of ticket readiness.

#### Scenario: Preserve Dan’s weekly bookings

- **WHEN** Dan’s week includes a 23:45 booking of 0.25 hours and a timed booking of 0.75 hours at 04:00
- **THEN** the first starts at 85500 and ends at 86400 and the second retains a start of 14400 and 2700 seconds
- **AND** a weekly JSON round trip preserves the original time values, notes and membership without per-ticket amounts

#### Scenario: Preserve other owners in separate web fixtures

- **WHEN** Andi books 09:01–09:29 and Seb records an unscheduled half hour in their respective weeks
- **THEN** Andi’s activity starts at 32460 and lasts 1680 seconds and Seb’s has a null start and lasts 1800 seconds
- **AND** the same duration of 1680 seconds is rejected for Dan
