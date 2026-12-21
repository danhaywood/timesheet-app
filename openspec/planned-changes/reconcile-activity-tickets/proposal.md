# Reconcile activity tickets before export

[Roadmap](../README.md) · Outline proposal

## Why

Dan needs to resolve missing DSP work items and incomplete breakdowns for his own time without blocking initial capture.

## Proposed scope

Show export readiness by owner, client and period in the backend web app, including unscheduled activities.
Offer an outstanding-items filter and distinguish missing tickets, insufficient increments, missing amounts and totals above or below the duration.
Offer numeric edits and a segmented slider for Dan's DSP bookings.
Preserve Seb's supplied per-ticket amounts during import.
Dragging a divider transfers whole booking increments between neighbouring tickets and preserves their combined hours.
Explain why a DSP export is blocked and revalidate at export time.
Keep Android capture independent of this workflow.

## Demonstration

Start with three manual allocations of 1.00 h on Dan's three-hour activity.
Move the first divider by two increments to produce 1.50, 0.50 and 1.00 h.
Verify the total stays at 3.00 h and the activity is ready for DSP.
Verify an untagged ECP activity is ready without reconciliation.
