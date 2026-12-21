# Import Andi's ECP timesheets

[Roadmap](../README.md) · Outline proposal

## Why

Andi supplies a timesheet with exact start and end times for one ECP project and ticket.
The operator needs to record the intervals without requiring Andi to sign in.

## Proposed scope

Import Andi's timesheet through the backend web application into the [timesheet domain](../../changes/archive/2026-12-20-establish-timesheet-domain/proposal.md).
Select an ECP [invoicing period](../introduce-invoicing-periods/proposal.md) and flag and ignore rows outside its inclusive dates before validating intervals.
Use Andi as the owner and one configured ECP project and ticket for all rows.
Read Date, From, To and Duration, preserve each interval to the minute and check its elapsed time against the supplied duration.
Flag discrepancies for review.
Apply [Andi's booking rules](../../changes/archive/2026-12-21-refine-owner-booking-rules/proposal.md) and allocate each activity's full duration to the configured ticket.
Sum the source minutes before rounding reporting totals to 0.01 h.

## Demonstration

Import 05:55–09:30 and 09:50–11:59 on 29 April 2026.
Verify that Andi has two ECP activities of 215 and 129 minutes on the same project and ticket.
Count each interval once and report 344 minutes as 5.73 h.

## Questions before implementation

Where should the operator configure the shared ECP project and ticket?
How should conflicting durations, repeat uploads and corrections to previously imported intervals be handled?
