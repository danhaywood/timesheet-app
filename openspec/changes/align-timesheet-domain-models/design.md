## Context

The [proposal](proposal.md) covers the connected web editor, Android, Causeway and the executable contract.
The standalone web sample is independent.
The original [sync design](../archive/2026-12-21-define-timesheet-sync-contract/design.md) uses wall-clock minutes and two-place decimal hours for Dan.
A single minute of Andi’s time cannot be represented exactly in hundredths of an hour.

## Goals / Non-Goals

Define a weekly read model and executable examples of the invariants that subsequent edits must preserve.
Leave application code, database migration, transport integration, shared Kotlin compilation, authentication and sync delivery to later stages.

## Decisions

### Keep the existing formats readable

Publish a separate week schema with `schemaVersion: 2` in contract test resources.
Retain the v1 day fixtures and transport trials.
Use one owner per week and keep the web owner selector separate.
Mobile examples restrict both bookings and catalogue data to Dan’s authorised scope.
Use UUID strings, ISO local dates and independent nonnegative integer revisions.
Match a day by owner and date, including when it has no persistent ID.
Treat the version of the schema separately from entity revisions.

### Map the four representations explicitly

| v2 concept | Android and Room | Causeway | Connected Web | Existing contract |
| --- | --- | --- | --- | --- |
| Owner | Implicit Dan | TimesheetOwner | Selected owner, step and minute rule | Dan UUID |
| Client | Included and prefix | Included, policy and prefix | Embedded in Palette | Itemised flag and prefix |
| Project | ARGB, alias rows, position and description | Hex colour, comma-separated aliases, position | Palette subset | Client, name, position and active |
| Ticket | Title and description | Summary and description | WorkItem summary | Summary and description |
| WorkingDay | Rows grouped by date | Versioned aggregate | Day with entries | Date and revision |
| Activity | Allocation with minute bounds and description | Nullable start, seconds and notes | Entry with start and seconds | Booking with minutes and decimal hours on the wire |
| ActivityTicket | LinkRow without amount | Versioned link with nullable seconds | Link with nullable seconds | Link with decimal hours on the wire |

Use independent client, project and ticket collections with UUID references.
Use `included`, `ticketPolicy` (OPTIONAL or ITEMISED) and nullable `ticketPrefix` on clients.
Preserve `description`, ordered `aliases`, `palettePosition`, `active` and RGB `#RRGGBB` on projects.
Keep ticket `summary` and `description` separate from activity `notes`.
Use locale-independent uppercase after trimming for ticket identity within a client and expand prefixes only during interactive entry.
Resolve confirmed starter mappings before adopting server UUIDs and flag missing client references or ambiguous matches.

### Preserve time and edit intent

Carry the owner's `incrementSeconds` and whole-minute entry mode.
Map local starts to nullable `startSecond`, durations to positive `durationSeconds` and link amounts to nullable `allocatedSeconds`.
Convert Dan’s v1 values exactly with integer minutes times 60 and decimal hours times 3600.
Require exact reverse conversion where v1 applies.
Keep readiness separate from booking validity and preserve all unscheduled and off-screen work.
Use a distinct reference operation for correcting an activity’s project while retaining its ID.
The project’s own client remains immutable.

### Keep the reference model independent

Use the existing Maven contract suite to check schema, references and edit outcomes on synthetic data.
Later, 24c.2 can consume these same fixtures in common Kotlin tests and 24c.3 can compare Java projections against them.
Keep the Kotlin DTO library independent of Room, JPA and UI state.

## Risks / Trade-offs

- The browser sends the original day and project back for conflict checks in DayEdits.
  Keep the existing WeekView stable while adding the new projection and test old commands during migration.
- Room cannot currently express unscheduled time or allocated seconds.
  Mark unrepresentable values explicitly and retain the source data until 24c.5 can store it.
- Causeway currently replaces links during transfer and rejects project changes in DayEdits.
  Test the intended outcomes here and correct the implementation in 24c.3.
- A single week cannot prove a ticket is unused elsewhere.
  Require an authoritative reference check before deletion and retain local draft and history protections.

## Migration Plan

Add fixtures and checks alongside v1 without changing live readers or persisted records.
Keep v1 available if a consumer cannot decode v2 and reject unsupported versions explicitly.
Introduce and migrate real consumers in the [staged sync plan](../../planned-changes/synchronise-timesheets/proposal.md).
