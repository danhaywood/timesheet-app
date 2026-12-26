# Timesheet domain

## Purpose

Support authenticated administration of timed and duration-only work across multiple owners and enforce client-specific export readiness in Causeway.
## Requirements
### Requirement: Authenticated administration
The backend SHALL use the four SimpleApp-style Maven modules and require authentication for Wicket timesheet administration.
One authenticated operator SHALL be able to manage multiple owners without creating their login accounts.

#### Scenario: Start with development data
- **WHEN** development fixtures are explicitly enabled
- **THEN** the operator can access Dan, Seb, Andi and the Android catalogue of four clients and thirteen projects
- **AND** an anonymous visitor cannot read or mutate bookings

#### Scenario: Start normally
- **WHEN** starting without development fixtures
- **THEN** the application does not populate the sample catalogue

### Requirement: Catalogue identity and permanent ownership
The backend SHALL identify clients and projects by immutable codes unique within each type, including retired records.
It SHALL retain globally unique normalised client and project names, ordered project aliases, nullable descriptions, colours, palette position and active state.
Each project SHALL have exactly one client fixed at creation forever.
Tickets SHALL have a globally unique immutable normalised textual number, one permanent client and optional details.

#### Scenario: Keep the original client
- **WHEN** an operator edits, retires or reactivates a project, even before any bookings exist
- **THEN** its client and code stay unchanged and client reassignment is unavailable

#### Scenario: Scope ticket links
- **WHEN** a second client tries to register or attach an existing ticket number
- **THEN** both operations fail without changing the original ticket or bookings

#### Scenario: Edit a description independently

- **WHEN** the operator sets, edits and clears a project description and reloads the project
- **THEN** the saved description reflects each edit and its aliases, palette position, client and code remain unchanged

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

### Requirement: Exact totals before reporting
The backend SHALL sum exact durations within each requested group before rounding Andi's reported hours to the nearest 0.01 h.

#### Scenario: Sum the original minutes
- **WHEN** Andi records 03:42–05:10, 05:27–06:48, 09:05–09:57 and 09:59–10:27 on 28 April 2026 for the same ECP project
- **THEN** the day, project and client totals each report 249 minutes as 4.15 h
- **AND** a report for the 28-minute entry alone shows 0.47 h without altering its recorded duration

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

### Requirement: Client catalogue administration in Wicket

Wicket SHALL show Projects, Tickets and Invoicing Periods on the Client page in separate tabs.
The project and ticket collections SHALL list only the open client's records, include inactive projects and support creation and confirmed deletion without requiring the operator to reselect the client.
The backend SHALL reject cross-client or stale targets and refresh the affected collection after successful changes.

#### Scenario: Create and reopen client records

- **WHEN** an operator opens DSP with prefix WI#, creates an unused project and enters a new numeric ticket number 1234567
- **THEN** the project and WI#1234567 appear under DSP immediately and after reopening
- **AND** neither appears under ECP and invoicing periods remain accessible

#### Scenario: Enforce ownership and generation

- **WHEN** an action on DSP receives an ECP record or a stale reference to a ticket since recreated under the same number
- **THEN** the request fails without modifying either catalogue or recording a deletion

#### Scenario: Cancel or confirm removal

- **WHEN** an operator cancels deletion of an unused project or ticket and then repeats the action and confirms
- **THEN** cancellation preserves the record and confirmation removes it from the refreshed list
- **AND** the next catalogue snapshot contains deletion evidence for the correct generation and a deleted project code remains reserved

### Requirement: Non-cascading project and ticket deletion

Every backend project deletion path SHALL reject a project referenced by any activity across owners and dates, even if the project is inactive.
No project deletion action SHALL offer or accept an option to remove related data.
The operator SHALL be able to deactivate a referenced project while preserving all bookings and links.
Ticket deletion SHALL reject any ticket linked to a booking.
Rejected deletions SHALL preserve the catalogue, bookings, working days, ticket links and sync evidence.

#### Scenario: Protect history from either Wicket page

- **WHEN** an operator tries to delete a project used by another owner in a past period from Client or Project
- **THEN** deletion is blocked and the operator is directed to deactivation
- **AND** deactivating the project preserves the history and cannot make the project deletable

#### Scenario: Remove the former cascade route

- **WHEN** a caller inspects project deletion in Wicket or the generated action schema
- **THEN** no remove-related-data argument is available and the previous destructive invocation cannot remove bookings
- **AND** a confirmed deletion of an unused project still succeeds from the Project page

#### Scenario: Protect a newly referenced record

- **WHEN** a booking or ticket link commits after the deletion choices were shown but before removal
- **THEN** deletion fails without losing the new reference or publishing a deletion marker

#### Scenario: Reject a linked ticket

- **WHEN** a ticket linked on another date is selected for deletion from Client or the global menu
- **THEN** the ticket and its booking remain and the operator sees why deletion was refused

### Requirement: Catalogue menu and identity layout

Wicket SHALL display Delete Ticket exactly once alongside Tickets and Create Ticket under Clients, Projects & Tickets.
Client and Project SHALL each display their immutable Code once in Identity and retain UUID in Metadata.

#### Scenario: Inspect navigation and business keys

- **WHEN** the operator opens the catalogue menu and visits a client and its project
- **THEN** the ticket actions are grouped together and no empty Other menu remains
- **AND** each Identity fieldset shows the read-only code beside the editable business details
