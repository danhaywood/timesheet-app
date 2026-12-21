# Edit the timesheet on the web

[Roadmap](../README.md) · Outline proposal

## Why

The same working day should be available through the future Java web application.

## Proposed scope

Connect the [weekly Compose preview](../../changes/archive/2026-12-20-scaffold-compose-web/proposal.md) to the [Causeway domain](../../changes/archive/2026-12-20-establish-timesheet-domain/proposal.md).
Use the same domain operations from Wicket and Compose and protect access on the VPS.
Show timed activities on the timeline and duration-only bookings without assigning start times.
Offer tickets across projects of the selected client and allow incomplete breakdowns during capture.
Expose owner-scoped GraphQL Simple reads and transactional mutations following the [sync contract](../../specs/timesheet-sync-contract/spec.md).

## Demonstration

Create a project and activity in Wicket and check the result in Compose.
Update the activity and verify the change in both views.
Demonstrate rejection of overlapping timed work for one owner and of unauthorised access.
