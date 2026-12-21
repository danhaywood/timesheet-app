# Import Seb's DSP spreadsheets

[Roadmap](../README.md) · Outline proposal

## Why

Seb supplies DSP work as dated ticket rows in half-hour increments.
The operator needs to record these rows without inventing time slots or requiring Seb to sign in.

## Proposed scope

Import Seb's spreadsheet through the backend web application into the [timesheet domain](../../changes/archive/2026-12-20-establish-timesheet-domain/proposal.md).
Read the date, ticket number, description and hours from each row.
Map the row to Seb and a DSP project, resolve the ticket within DSP and preserve the description.
Apply [Seb's booking rules](../../changes/archive/2026-12-21-refine-owner-booking-rules/proposal.md) and flag missing or invalid data for review.
Record one unscheduled activity per row and allocate its full duration to the ticket.
Keep repeated rows for the same date and ticket distinct.

## Demonstration

Import the 2.00 h and 6.00 h rows for ticket 1389852 on 7 December 2026.
Verify that Seb has two unscheduled DSP activities with matching ticket allocations and a total of 8.00 h.

## Questions before implementation

How should the operator identify the DSP project when the spreadsheet has no project column?
How should a repeat upload or corrected spreadsheet be handled while preserving legitimate repeated rows?
