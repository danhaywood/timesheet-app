# Timesheet sync contract

## Purpose

Define how Android and Causeway exchange saved edits, preserve concurrent work and recover from interrupted synchronisation using GraphQL Simple.
## Requirements
### Requirement: Authorised mobile scope

The contract SHALL provide executable examples of authorised exchanges for Dan’s saved activities and reference data.
It SHALL preserve local dates, quarter-hour timed boundaries, exact booked hours and required start times for Dan.
It SHALL exclude other owners’ bookings and uncommitted proposals.

#### Scenario: A day contains multiple types of bookings

- **WHEN** Dan changes notes on a 23:45 booking of 0.25 hours while Seb has duration-only work on the same date
- **THEN** the booking ends at 24:00 on the original date and Seb’s duration remains unchanged
- **AND** mobile can neither read nor modify Seb’s booking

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
- **THEN** the web edit survives and the shared comparison identifies the displaced deletion as overridden
- **AND** a web deletion concurrent with a phone edit keeps the deletion and identifies the overridden phone edit without resurrecting the activity

#### Scenario: Offline deletion alone

- **WHEN** the web leaves the agreed activity unchanged and the phone deletes it
- **THEN** the accepted deletion propagates without changing project status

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

### Requirement: Durable pending operations and receipts

The contract SHALL count outstanding committed logical edits across dates once each until explicit acknowledgement or resolution.
It SHALL exclude drafts and failed writes and define safe coalescing, Undo, Redo and idempotent replay.

#### Scenario: A reply is lost

- **WHEN** a boundary adjustment and another day’s deletion are pending and the first reply is lost
- **THEN** restart and retry retain two pending operations until a matching receipt arrives
- **AND** replay returns the same result without advancing the day again and duplicate acknowledgements leave one pending
- **AND** reusing the operation ID with different content fails

#### Scenario: Revise pending work

- **WHEN** repeated unsent changes to one field coalesce and are undone to the original value
- **THEN** the count falls from one to zero and Redo restores one
- **AND** Undo after dispatch creates a dependent compensation and a conflict stays counted until resolved

### Requirement: Incremental recovery

The contract SHALL deliver changes and deletion markers in resumable pages and protect pending edits during replay and snapshot recovery.

#### Scenario: Interrupted download

- **WHEN** a page fails halfway through application
- **THEN** its cursor stays unchanged and retry applies the complete page without duplicating data or resurrecting deletions
- **AND** expiry of the cursor allows a fresh snapshot with pending operations and their identities intact

### Requirement: Comparable transport trial

The change SHALL include reproducible GraphQL and REST exchanges on identical fixtures and a recommendation accounting for correctness, request counts, body sizes and Android and Causeway implementation effort.

#### Scenario: Load only needed fields

- **WHEN** the caller loads a day and then opens a ticket
- **THEN** the first response includes project names and ticket numbers and the second supplies requested details
- **AND** the comparison records the work to change the selected fields

#### Scenario: Ambiguous mutation result

- **WHEN** a shared boundary mutation returns a conflict, partial error or lost reply
- **THEN** neither adapter treats it as an acknowledgement
- **AND** retry of an already committed operation confirms exactly one adjustment

### Requirement: Built-in Causeway viewers

The comparison SHALL exercise Restful Objects and both generated GraphQL schema styles using the actual Timesheet backend and report observed differences separately from custom adapters.

#### Scenario: Compare native operations

- **WHEN** a client reads equivalent bookings, opens a ticket, requests notes and adjusts a shared boundary through each viewer
- **THEN** the run verifies returned data and persisted effects and records request counts and UTF-8 body sizes
- **AND** the report identifies differences in client work, backend changes and safe retry support

### Requirement: Android sync transport

The sync contract SHALL specify Causeway GraphQL Simple for Android reads and generated GraphQL mutations for atomic writes.
The server SHALL enforce owner scope, revision checks and operation receipts independently of the schema configuration.

#### Scenario: Retry after an intervening web edit

- **WHEN** Android retries a committed GraphQL boundary mutation with its original operation UUID after the web changes the boundary again
- **THEN** the server returns the original receipt and preserves the later web edit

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

### Requirement: Private read-only mobile exchange

The contract SHALL provide executable examples of a single authenticated weekly read over private HTTPS using Tailscale Serve identity.
The response SHALL include the complete current catalogue while limiting activities to the authenticated owner.
The phone SHALL require neither an application-issued credential nor a Wicket session.

#### Scenario: Obtain a scoped week

- **WHEN** the authorised phone posts the generated MyWeek request with only a local Monday and the `X-Timesheet-Mobile: 1` header to `/graphql`
- **THEN** it receives the canonical week for the owner identified by the trusted Serve email in one round trip
- **AND** the shared decoder validates the original response bytes and preserves the internal owner UUID for synchronisation

#### Scenario: Decode the complete catalogue

- **WHEN** Dan requests a week with DSP bookings while ECP has only another owner’s bookings
- **THEN** the executable example includes DSP, ECP, unused clients, inactive projects and shared ticket details
- **AND** the mobile decoder accepts the original response with only Dan’s bookings and no other owner’s notes

#### Scenario: Protect existing server references

- **WHEN** a subsequent mobile response identifies a different owner from the existing server references
- **THEN** validation rejects the result without replacing the preview or reassigning local work

#### Scenario: Distinguish missing identity from denied scope

- **WHEN** a request reaches the configured private mobile route without a Serve identity
- **THEN** the application returns HTTP 401 without private data
- **AND** an unapproved login or a request for another owner receives HTTP 403 without protected data

#### Scenario: Lose private connectivity

- **WHEN** Tailscale disconnects or a device loses network access before a read completes
- **THEN** the contract examples distinguish transport failure from an empty week and from HTTP denial
- **AND** recovery requires no public endpoint, local data reset or replay of pending edits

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

### Requirement: Activity comparison and exchange

The contract SHALL publish approved GraphQL Simple documents, schema, executable HTTP examples and shared Kotlin codecs for snapshots, changes, commands and receipts.
It SHALL identify activities by UUID and compare notes, interval, project and ordered membership with their last agreed values.
It SHALL combine compatible edits, preserve one-sided changes and prefer the changed server value only for genuinely competing changes to the same unit.
Intervals and paired boundary or transfer effects SHALL each remain atomic.

#### Scenario: Independent and competing corrections

- **WHEN** Android changes duration while the web changes notes
- **THEN** both changes survive even if the day revision has advanced
- **AND** competing notes keep the web text without losing an independent phone duration change

#### Scenario: Incompatible intervals

- **WHEN** the phone moves a start while the web changes the duration of that interval
- **THEN** the full web interval survives without combining the two endpoints
- **AND** a competing change to one side of a paired boundary prevents applying just the other side

#### Scenario: Membership patch

- **WHEN** an activity patch omits ticketNumbers, supplies an empty list or supplies null
- **THEN** the respective outcomes are preserve, clear and reject
- **AND** replacement requires distinct ordered full numbers belonging to the resulting project’s client

#### Scenario: Validate the wire exchange

- **WHEN** JVM and WasmJS decode a partial page, mismatched receipt or GraphQL error
- **THEN** neither consumer advances a cursor or acknowledges delivery
- **AND** the existing weekly, catalogue and browser exchanges remain compatible
