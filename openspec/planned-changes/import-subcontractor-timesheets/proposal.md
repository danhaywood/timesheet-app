# Import subcontractor timesheets

[Roadmap](../README.md) · Outline proposal

## Why

Seb and Andi supply spreadsheets and will not sign in to the timesheet application.

## Proposed scope

Provide backend web imports for Seb's DSP and Andi's ECP spreadsheets.
Map project codes, dates, reported hours and any ticket numbers to the [same domain](../../changes/archive/2026-12-20-establish-timesheet-domain/proposal.md) used for Dan.
Preserve two-decimal hours without quarter-hour rounding or invented start times.
Keep supplied work item amounts and flag missing DSP breakdowns for reconciliation at export.

## Demonstration

Import 2.20 h for Seb and 1.35 h for Andi without any timeline placement.
Verify the correct owner, client, project and supplied ticket amounts and count each duration once.

## Questions before implementation

Confirm row granularity, date availability, duplicate detection and corrected submissions against anonymised sample files.
