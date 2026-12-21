## Why

Seb supplies DSP time as dated spreadsheet rows, so the operator currently has to retype each activity and allocate its hours by hand.
[Activity 19](../../planned-changes/README.md) should preserve what Seb reported, including repeated work on the same ticket, without requiring him to sign in.

## What Changes

- Add **Timesheets → Import Seb's DSP Timesheet** to the authenticated Wicket application.
- Choose one active DSP project and paste Date, Ticket, Description and Hours from the spreadsheet in that order.
- Preview the source rows, destination, totals by date and ticket, new ticket numbers and any errors before writing.
- Record a separate unscheduled activity for each accepted row, preserve its description in Notes and allocate the entire duration to its DSP ticket.
- Require positive multiples of 0.50 hours and explain invalid values against the original rows.
- Skip already matching days, flag differing DSP days for manual correction and save all new days together on confirmation.
- Leave shared ticket details and existing activities intact.

For example, the 2.00 h and 6.00 h rows for ticket 1389852 on 7 December 2026 produce two activities and two allocations totalling 8.00 h.

## Capabilities

### New Capabilities

- `seb-dsp-timesheet-import` covers source data, preview, review, confirmation and repeat imports.

### Modified Capabilities

None.
The import uses the existing [owner precision, working day and DSP readiness rules](../../specs/timesheet-domain/spec.md).

## Impact

The backend domain, Wicket menu, persistence tests and operator documentation change.
The [connected weekly editor](../archive/2026-12-21-introduce-causeway-backend/proposal.md) displays the resulting activities on refresh through the existing API.
[Andi's ECP import](../../planned-changes/import-andi-ecp-timesheets/proposal.md), exports, Android and mobile synchronisation remain separate work.
