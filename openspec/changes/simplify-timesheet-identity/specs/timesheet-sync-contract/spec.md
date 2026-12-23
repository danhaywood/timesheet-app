## MODIFIED Requirements

### Requirement: Stable catalogue identity

The contract SHALL version clients, projects and tickets independently, require a permanent client on each project and preserve immutable client and globally unique project codes through renames and deactivation.
It SHALL reconcile independently created starter identities before dependent writes and require resolution for uncertain matches.

#### Scenario: Bootstrap and edit offline

- **WHEN** separate installations have different internal IDs for the same confirmed DSP and TDA1 starter records
- **THEN** exchanges use the same codes without duplicating records or losing preferences
- **AND** an offline new client is established before its new project and renaming that client preserves the reference

#### Scenario: Retire and restore a project

- **WHEN** TDA1 is deactivated and later reactivated
- **THEN** its palette visibility follows its active status and its position, activities, tickets and totals survive both changes

#### Scenario: Reject a legacy reassignment

- **WHEN** an older phone submits a different client for an established project, even without bookings
- **THEN** the original client remains unchanged and the attempted edit and its dependencies await explicit resolution

#### Scenario: Preserve historical bookings

- **WHEN** Causeway supplies an activity with its legacy archive flag set
- **THEN** the contract includes the booking without an archive field and emits no deletion

### Requirement: Client tickets and reconciliation

The contract SHALL resolve tickets by globally unique normalised number, require matching client ownership and version shared details separately from activity notes.
It SHALL use activity revisions for membership conflicts, preserve omitted ticketNumbers, reject null and replace membership on an explicit list without requiring export readiness.

#### Scenario: Concurrent ticket creation

- **WHEN** two devices submit “WI#001” and “ wi#001 ” for DSP and a third submission uses “WI#001” for ECP
- **THEN** DSP resolves to one ticket, the ECP submission fails and conflicting details require resolution

#### Scenario: Existing case variants

- **WHEN** two existing backend ticket IDs match one normalised number for the same client
- **THEN** neither ID is silently chosen and dependent edits await resolution

#### Scenario: Omit or remove tags

- **WHEN** a notes edit omits tickets on a reconciled DSP activity
- **THEN** all numbers and the duration survive
- **AND** a subsequent explicit empty list removes every link while retaining the activity and marking its DSP breakdown incomplete

#### Scenario: Move a ticket or change duration

- **WHEN** a ticket moves between eligible TDA1 and TDA2 activities
- **THEN** one edit changes both memberships or neither, preserves both durations and rechecks both activities
- **AND** a stale activity revision prevents the transfer

### Requirement: Canonical weekly exchange

The contract SHALL provide one machine-checkable week schema, executable examples and a mapping across Android, Causeway and connected Compose Web.
Each week SHALL carry one authorised owner, booking rules, scoped catalogue and seven consecutive local dates from Monday with independent revisions for persisted records.
Days SHALL use owner and local date with an explicit persisted flag, and activities SHALL carry UUIDs, project codes and ordered lists of distinct compatible ticket numbers.
The contract SHALL use the same weekly representation for both clients, omit schema version fields and represent days within weeks.

#### Scenario: Read a sparse mobile week

- **WHEN** a Dan fixture contains one persisted day, six absent days and another owner has work in the same period
- **THEN** only Dan’s authorised data appears and the six absent dates have persisted false, zero revisions and empty activity lists
- **AND** all references resolve without creating records or exposing an activity archive flag

#### Scenario: Reject incompatible inputs

- **WHEN** a week includes a schema version field, duplicates a date or references an unknown project
- **THEN** contract checks reject it without silently dropping data

### Requirement: Exact weekly time values

The contract SHALL use integer local start seconds when scheduled and positive duration seconds, preserving owner increments, unscheduled work, ticket numbers and export readiness.
DSP readiness SHALL require exactly one ticket and the activity SHALL contribute its duration once for any ticket count.
It SHALL reject overlapping timed bookings and invalid boundaries independently of export readiness.

#### Scenario: Preserve Dan’s weekly bookings

- **WHEN** Dan’s week includes a 23:45 booking of 0.25 hours and an unscheduled booking of 0.75 hours
- **THEN** the first starts at 85500 and ends at 86400 and the second retains a null start and 2700 seconds
- **AND** a weekly JSON round trip preserves the original time values, notes and membership without per-ticket amounts

#### Scenario: Preserve other owners in separate web fixtures

- **WHEN** Andi books 09:01–09:29 and Seb records an unscheduled half hour in their respective weeks
- **THEN** Andi’s activity starts at 32460 and lasts 1680 seconds and Seb’s has a null start and lasts 1800 seconds
- **AND** the same duration of 1680 seconds is rejected for Dan

### Requirement: Complete weekly catalogue

The contract SHALL represent clients independently of projects, including totals preference, ticket policy and nullable prefix.
It SHALL preserve permanent project ownership, RGB colour, palette position, active state, ordered aliases and nullable description.
It SHALL keep ticket summary and description separate from notes and canonicalise globally unique ticket numbers by trimming and locale-independent uppercasing.

#### Scenario: Retain unused and retired records

- **WHEN** a client has no projects and a retired project on another client has aliases and a description
- **THEN** both clients survive the exchange and the retired project retains its settings and historical bookings

#### Scenario: Distinguish complete numbers from shorthand

- **WHEN** a DSP response includes "001" and "WI#001" and the user enters " wi#001 "
- **THEN** the two wire numbers remain distinct and the input resolves to "WI#001" without a second prefix
- **AND** another client cannot claim either number

### Requirement: Identity preservation during corrections

The contract SHALL demonstrate atomic project corrections and ticket transfers, distinguish omitted fields from explicit clearing and protect tickets referenced outside the displayed week.

#### Scenario: Correct a project without recreating a booking

- **WHEN** Dan changes an activity to another active project of the same client and omits ticket changes
- **THEN** its UUID, ticket numbers and duration survive and the day revision advances once
- **AND** a correction retaining incompatible cross-client links fails without changing the day

#### Scenario: Preserve or clear membership explicitly

- **WHEN** a notes edit clears notes with explicit null and omits membership on an hour tagged with two tickets
- **THEN** both numbers survive and moving one number within the day preserves both activity durations
- **AND** explicit empty membership clears the remaining links on the source and updates readiness without deleting time

#### Scenario: Protect references beyond a week

- **WHEN** a ticket appears unused in the week but another day references it or a local draft or undo history protects it
- **THEN** the applicable server or local check prevents deletion and preserves the reference
