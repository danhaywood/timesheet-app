## MODIFIED Requirements

### Requirement: Catalogue identity and permanent ownership
The backend SHALL retain stable UUIDs, globally unique normalised client and project names, ordered project aliases, nullable descriptions, colours, palette position and active state.
Each project SHALL have exactly one client fixed at creation forever.
Tickets SHALL be unique by client and textual number with optional details.

#### Scenario: Keep the original client
- **WHEN** an operator edits, retires or reactivates a project, even before any bookings exist
- **THEN** its client and UUID stay unchanged and client reassignment is unavailable

#### Scenario: Scope ticket links
- **WHEN** two clients use the same ticket number
- **THEN** their tickets remain distinct and activities accept only distinct links from their own client

#### Scenario: Edit a description independently

- **WHEN** the operator sets, edits and clears a project description and reloads the project
- **THEN** the saved description reflects each edit and its aliases, palette position, client and UUID remain unchanged

### Requirement: Persistent working days
The backend SHALL enforce one working day per owner and date, positive durations in whole owner increments, optional time placement and non-overlap for timed bookings.
It SHALL count each activity once regardless of ticket count, retain historical bookings without an independent activity archive state and advance the day version on child changes.

#### Scenario: Book time independently
- **WHEN** Dan records adjacent quarter-hour activities ending at 24:00 and Seb records 2.50 hours without a start on the same date
- **THEN** their totals remain independent and Seb has no calculated start or end

#### Scenario: Change a day atomically
- **WHEN** a shared boundary changes or a ticket moves between activities
- **THEN** both sides change together or neither changes
- **AND** an overlap, invalid increment or stale concurrent edit cannot corrupt the day

#### Scenario: Retain previously archived work

- **WHEN** a database containing a previously archived booking on a retired project is upgraded
- **THEN** the booking remains included once with its original identity, timing, notes, ticket links and allocations
- **AND** there is no independent activity archive control or field in the exposed model
