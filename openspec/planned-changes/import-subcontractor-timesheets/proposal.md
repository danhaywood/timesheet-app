# Import subcontractor timesheets

[Roadmap](../README.md) · Outline proposal

## Why

Seb and Andi supply spreadsheets and will not sign in to the timesheet application.

## Proposed scope

Provide backend web imports for Seb's DSP and Andi's ECP spreadsheets.
Map project codes, dates, reported hours and any ticket numbers to the [same domain](../../changes/archive/2026-12-20-establish-timesheet-domain/proposal.md) used for Dan.
Apply the [owner booking rules](../../changes/archive/2026-12-21-refine-owner-booking-rules/proposal.md) to each row.
For Seb, preserve the date, DSP ticket, description and half-hour duration without assigning a start time.
Allocate the full row duration to the supplied ticket and flag invalid or missing data for review.
Keep repeated entries for the same date and ticket distinct.
For Andi, retain the date and exact start and end minutes, check the supplied duration and use one configured ECP project and ticket for all rows.
Keep the source minutes through aggregation.

## Demonstration

Import Seb's 2.00 h and 6.00 h rows for ticket 1389852 on 7 December 2026 as two entries totalling 8.00 h.
Import Andi's 05:55–09:30 entry on 29 April 2026 as 215 minutes.
Verify the correct owner, client, project and supplied ticket amounts and count each duration once.

## Questions before implementation

Confirm project mapping, how to detect repeat uploads and how to handle corrections or conflicting duration fields.
