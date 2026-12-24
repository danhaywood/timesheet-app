## MODIFIED Requirements

### Requirement: Persistent working days
The backend SHALL identify each working day by owner and local date, enforce uniqueness of that pair and preserve activity UUIDs.
It SHALL enforce positive durations in whole owner increments, placement according to recordsTimes and timed endpoints within the same local day.
It SHALL count each activity once regardless of ticket count, retain historical bookings without an independent activity archive state and advance the day version on child changes.

#### Scenario: Book time independently
- **WHEN** Dan records adjacent quarter-hour activities ending at 24:00 and Seb records 2.50 hours without a start on the same date
- **THEN** their totals remain independent and Seb has no calculated start or end

#### Scenario: Change a day atomically
- **WHEN** a shared boundary changes or a ticket moves between activities
- **THEN** both sides change together or neither changes
- **AND** a newly introduced manual overlap, invalid increment or incompatible stale edit cannot corrupt the day

#### Scenario: Retain previously archived work

- **WHEN** a persistent store with a booking on a retired project reopens
- **THEN** the booking remains included once with its original identity, timing, notes and ticket numbers
- **AND** there is no independent activity archive control or field in the exposed model

### Requirement: Deferred work item checks
The backend SHALL allow zero or more distinct compatible tickets at capture and mark a DSP activity ticket-ready exactly when it has one ticket.
ECP, Home and HAL SHALL allow untagged activities.
Membership and duration corrections SHALL recompute ticket readiness and count the full duration once.

#### Scenario: Reconcile Dan's DSP time
- **WHEN** Dan books 0.50 hours with three DSP tickets
- **THEN** the booking saves and counts 0.50 hours but is unready
- **AND** removing two tickets makes it ticket-ready
- **AND** increasing the booking to 1.00 hours keeps it ready for that ticket

#### Scenario: Preserve decimal hours
- **WHEN** Seb books 2.50 DSP hours and Andi records 05:55–09:30 for ECP without tickets
- **THEN** Seb's 2.50 hours and Andi's 215 minutes are preserved and only Seb's booking needs itemisation

### Requirement: Owner booking precision
The backend SHALL configure booking precision independently of reporting precision per owner and enforce it on creation, correction and boundary changes.
The backend SHALL require starts for owners with recordsTimes true and prohibit starts for owners with recordsTimes false on every write.
It SHALL prevent ordinary changes of this policy once activities exist.
Authenticated operators SHALL be able to record and correct these bookings in Wicket.

#### Scenario: Keep Dan's quarter hours
- **WHEN** Dan records 09:00–09:45 and attempts to move the start to 09:05
- **THEN** the correction fails and the original 45 minutes remain intact

#### Scenario: Preserve Seb's separate DSP rows
- **WHEN** Seb records 2.00 h and 6.00 h without times for the same date and ticket
- **THEN** both activities remain distinct with no invented times and total 8.00 h
- **AND** a duration of 1.25 h is rejected because Seb uses 0.50 h increments

#### Scenario: Retain Andi's clock times
- **WHEN** Andi's 05:55–09:30 ECP booking is saved, reloaded and edited only to change the notes
- **THEN** both endpoints and the exact 215-minute duration survive
- **AND** its single ticket can carry the full duration without rounding

#### Scenario: Adjust a minute boundary
- **WHEN** the boundary between Andi's 09:01–09:29 and 09:29–09:53 entries moves to 09:30
- **THEN** the durations become 29 and 23 minutes and the total stays 52 minutes
- **AND** an overlapping correction or a boundary including partial minutes is rejected without changing either entry

#### Scenario: Enforce owner placement independently of increments

- **WHEN** Dan or Andi submits a duration without a start or Seb supplies a start
- **THEN** the operation fails without changing the day, including through imports and replication
- **AND** an operator cannot toggle recordsTimes for an owner with bookings through an ordinary edit

## ADDED Requirements

### Requirement: Retain activity creation origin

Every activity SHALL have one immutable origin assigned by its creation channel and preserved with its UUID.

#### Scenario: Correct work through a different channel

- **WHEN** Android creates a booking, the browser or Wicket creates another and either spreadsheet importer creates a third
- **THEN** their origins are ANDROID, WEB and IMPORT respectively
- **AND** a web correction of the first preserves ANDROID after reload and a conflicting origin patch is rejected

### Requirement: Preserve recorded clashes without creating new manual clashes

The domain SHALL retain distinct individually valid overlapping activities through trusted replication.
Interactive edits SHALL reject any increase in intersection duration for any pair of UUIDs, counting absent pairs as zero.
Imports SHALL retain their source-specific validation and adjustment rules.

#### Scenario: Resolve incrementally

- **WHEN** two replicated activities overlap for 30 minutes
- **THEN** a notes correction, reduction to 15 minutes and subsequent elimination or deletion are allowed
- **AND** moving the clash onto a third booking fails even if total excess time decreases
