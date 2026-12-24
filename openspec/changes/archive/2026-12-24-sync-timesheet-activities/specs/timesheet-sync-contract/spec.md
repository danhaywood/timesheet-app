## MODIFIED Requirements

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

## ADDED Requirements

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
