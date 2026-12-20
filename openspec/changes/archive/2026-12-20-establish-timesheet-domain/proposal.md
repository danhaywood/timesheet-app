# Establish the timesheet domain in Apache Causeway

[Roadmap](../../../planned-changes/README.md)

## Why

Dan records his own work and administers timesheets supplied by Seb for DSP and Andi for ECP.
One model should support chronological entries and hours booked against project codes without inventing start times.
Keep capture quick and enforce client-specific completeness when preparing an export.

## What Changes

- Replace the single-module scaffold with four Maven modules and expose the domain through Wicket.
- Fix each project's client at creation forever, including unused and retired projects.
- Make tickets optional for ECP, HAL and Home.
- Preserve all existing allocations after a duration correction and flag discrepancies until explicitly resolved.

## Capabilities

### New Capabilities

- `timesheet-domain` covers the authenticated backend catalogue, daily bookings and work item checks.

### Modified Capabilities

None.

## Impact

This change covers the backend and planned sync rules.
Android currently permits reassignment and will need alignment before synchronisation.
No Android, Compose or contract implementation changes are included.

## Application structure and access

Use the Causeway SimpleApp Maven structure under `backend/` with JPA and EclipseLink.

| Module | Responsibility |
| --- | --- |
| `module-timesheet` | Domain entities, values, actions, repositories and fixture personas |
| `module-timesheet-tests` | Domain unit and integration tests |
| `webapp` | Spring Boot assembly, Wicket, security and fixture scenarios |
| `webapp-tests` | Application smoke tests, access checks and metamodel validation |

Dan is the sole authenticated application user and can administer all three owners.
Seb and Andi supply spreadsheets and need no accounts.
Android captures Dan's own work.
Require authentication and authorisation for private data and operations on the VPS, including future APIs, imports and downloads.
Keep development credentials and sample data out of production.

## Domain and identity

- Give synchronisable records stable UUIDs and preserve identity across renames.
- A `TimesheetOwner` has a name, active status and booking increment.
  Keep ownership separate from the authenticated principal.
- A `Client` has a unique normalised name, a flag for inclusion in client totals and a ticket policy.
  Preserve the [existing client rules](../../../specs/client-management/spec.md), including Home's default exclusion from client totals.
- A `Project` belongs to one client and retains its name, colour, aliases, active status and palette order following the naming and palette provisions of the [project rules](../../../specs/project-management/spec.md).
  ECP calls these projects activity codes.
  For example, BA-CM (maint) and BA-CM (admin) are distinct projects.
- A `Ticket` belongs to one client and has a number stored as text, with optional title and description.
  Identify it by client and number, preserving punctuation and leading zeros.
  All projects of the same client can reference it.
  Different clients can use the same number independently.
- A persistent `WorkingDay` is the aggregate root, unique by owner and local date.
  It owns activities and carries an optimistic version.
- Each `Activity` belongs to one day and one project.
  Record booked hours, optional start time, optional notes and an independent archive flag initially set to false.
  Derive owner and date from the day, client from the project and end time only for timed activities.
- An `ActivityTicket` links an activity to a distinct eligible ticket and holds optional allocated hours.
  Reject duplicate links and tickets from a different client.
  Count the activity duration once in day, project and applicable client totals regardless of ticket count.

## Booking and reconciliation

Use decimal hours with two decimal places and exact arithmetic.
Keep the owner's booking increment independent of the client's ticket policy.

| Owner | Source | Increment | Example |
| --- | --- | --- | --- |
| Dan | Android or web | 0.25 h | A 30-minute DSP activity can fund two 15-minute work items |
| Seb | DSP spreadsheet | 0.01 h | 2.20 h against TDA1 and a work item |
| Andi | ECP spreadsheet | 0.01 h | 1.35 h against BA-CM (maint) |

Validate positive activity hours in whole owner increments.
Keep Dan's timed entries on quarter-hour boundaries.
Accept duration-only entries without assigning artificial time slots.
Within one day, timed activities may touch but must never overlap.
Unscheduled activities contribute to totals without occupying timeline space.
Represent an end at 24:00 on the recorded day.

Allow zero or more client tickets during capture, import and sync, even when a breakdown is incomplete or impossible.
DSP requires hours per work item at export for both Dan and Seb.
Every linked DSP ticket must receive at least one owner increment, in whole increments, and the sum must equal the activity duration.
ECP tickets are optional for Dan and Andi, and its PivotChart requires only project codes and hours.
Derive readiness from current data so correcting an activity cannot silently leave an invalid breakdown marked complete.

## Operations and boundaries

Exercise the model through Wicket before wiring in the Compose editor.
Route recording, rescheduling, removal and shared-boundary changes through the day.
Apply both sides of a boundary edit or ticket transfer atomically.
Advance the day version for child mutations and test concurrent edits, including two inserts with different IDs that would overlap.
Keep the day version separate from the future decision about how to merge compatible offline edits.

Use the Android starter catalogue of four clients and thirteen projects as development fixtures.
Resolve independently generated starter UUIDs in the [sync contract](../../../planned-changes/define-timesheet-sync-contract/proposal.md).
Leave spreadsheet parsing, interactive reconciliation, Compose editing, deployment and report generation to their respective changes.

## Demonstration

1. Create days for Dan and Seb on the same date and check they have independent totals.
2. Record adjacent activities for Dan, move their shared boundary and reject an overlapping edit without changing either activity.
3. Save 0.50 h for Dan on TDA1 with three DSP tickets.
   Show that export requires 0.75 h and that removing one ticket and allocating 0.25 h to each remaining ticket resolves it.
4. Record Seb's 2.20 h and Andi's 1.35 h without start times.
   Verify that only DSP requires a work item breakdown and that the ECP project total includes untagged time.
5. Verify that an unauthenticated visitor cannot read or change timesheets.
