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
The backend SHALL retain stable UUIDs, globally unique normalised client and project names, project aliases, colours, palette position and active state.
Each project SHALL have exactly one client fixed at creation forever.
Tickets SHALL be unique by client and textual number with optional details.

#### Scenario: Keep the original client
- **WHEN** an operator edits, retires or reactivates a project, even before any bookings exist
- **THEN** its client and UUID stay unchanged and client reassignment is unavailable

#### Scenario: Scope ticket links
- **WHEN** two clients use the same ticket number
- **THEN** their tickets remain distinct and activities accept only distinct links from their own client

### Requirement: Persistent working days
The backend SHALL enforce one working day per owner and date, positive hours in owner increments, optional time placement and non-overlap for timed bookings.
It SHALL count each activity once regardless of ticket count, keep archive status independent of retirement and advance the day version on child changes.

#### Scenario: Book time independently
- **WHEN** Dan records adjacent quarter-hour activities ending at 24:00 and Seb records 2.20 hours without a start on the same date
- **THEN** their totals remain independent and Seb has no calculated start or end

#### Scenario: Change a day atomically
- **WHEN** a shared boundary changes or a ticket moves between activities
- **THEN** both sides change together or neither changes
- **AND** an overlap, invalid increment or stale concurrent edit cannot corrupt the day

### Requirement: Deferred work item checks
The backend SHALL allow incomplete ticket capture and require DSP work item amounts to be positive whole owner increments summing to booked hours before export.
ECP, Home and HAL SHALL allow untagged activities.
The backend SHALL preserve explicit allocations on correction and flag any discrepancy.

#### Scenario: Reconcile Dan's DSP time
- **WHEN** Dan books 0.50 hours with three DSP tickets
- **THEN** the booking saves but needs at least 0.75 hours for those links
- **AND** removing one link and allocating 0.25 hours to each remaining ticket makes it ready
- **AND** increasing the booking to 1.00 hours leaves both amounts intact and flags the shortfall

#### Scenario: Preserve decimal hours
- **WHEN** Seb books 2.20 DSP hours and Andi books 1.35 ECP hours without tickets
- **THEN** both values are preserved and only Seb's booking needs itemisation
