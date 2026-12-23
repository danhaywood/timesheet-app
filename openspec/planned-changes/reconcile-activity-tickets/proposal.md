# Reconcile activity tickets before export

[Roadmap](../README.md) · Outline proposal

## Why

Dan can capture work with zero, one or several tickets.
DSP reporting requires exactly one ticket per activity so that each activity contributes its full duration to one work item.

## Proposed scope

Use the [activity ticket list](../../changes/archive/2026-12-23-simplify-timesheet-identity/proposal.md) to show export readiness by owner, client and period in the backend web app.
Include unscheduled activities and filter for missing or multiple tickets.
Let the operator assign a missing ticket, remove extra labels or split an activity into separate activities with one ticket each.
Require the operator to choose the durations and ticket assignments.
Preserve the owner, project, date, notes, total seconds and original time coverage, keeping unscheduled work unscheduled.
Validate owner increments and save the split atomically.
Keep one original activity UUID and issue fresh UUIDs for additional activities.
Preserve Seb’s supplied ticket durations as distinct bookings on import.
Recheck the single-ticket rule at DSP export and identify unresolved activities.
Keep capture, ordinary totals and clients with optional tickets independent of the export check.

## Demonstration

Record 09:00–10:00 for DSP with WI#1234567 and WI#1234568.
Verify the day gains one hour and DSP export flags the booking.
Split at 09:45 and assign one ticket to each resulting activity.
Verify the report shows 0.75 h and 0.25 h and the day still gains exactly one hour.
Verify a DSP booking without tickets also blocks export and an untagged ECP booking remains valid.
