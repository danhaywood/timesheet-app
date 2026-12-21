## Why

Seb supplies DSP time as dated spreadsheet rows, so the operator currently has to retype each activity and allocate its hours by hand.
[Activity 19](../../../planned-changes/README.md) should preserve what Seb reported, including repeated work on the same ticket, without requiring him to sign in.

## What Changes

- Add **Timesheets → Import Seb's DSP Timesheet** to the authenticated Wicket application.
- Paste cells directly from Seb's spreadsheet into Wicket.
  Accept the first four columns or all six columns with the activity description.
- Book every row under Seb on DSP project TDA2 automatically.
- Match Work Item ID within DSP and automatically create each missing ticket once on confirmation, using WI Description as its summary.
- Preview the source rows, destination, totals by date and ticket, new ticket numbers and any errors before writing.
- Record a separate unscheduled activity for each accepted row, preserve its activity description in Notes when available and allocate the entire duration to its DSP ticket.
- Require positive multiples of 0.50 hours and explain invalid values against the original rows.
- Skip already matching days, flag differing DSP days for manual correction and save all new days together on confirmation.
- Leave shared ticket details and existing activities intact.

The December example contains 34 activities on 10 dates, 10 distinct tickets and 68.00 hours.
The 2.00 h and 6.00 h rows for ticket 1389852 on 7 December 2026 produce two activities and two allocations totalling 8.00 h.

## Capabilities

### New Capabilities

- `seb-dsp-timesheet-import` covers source data, preview, review, confirmation and repeat imports.

### Modified Capabilities

None.
The import uses the existing [owner precision, working day and DSP readiness rules](../../../specs/timesheet-domain/spec.md).

## Impact

The backend domain, Wicket menu, persistence tests and operator documentation change.
The [connected weekly editor](../2026-12-21-introduce-causeway-backend/proposal.md) displays the resulting activities on refresh through the existing API.
[Andi's ECP import](../../../planned-changes/import-andi-ecp-timesheets/proposal.md), exports, Android and mobile synchronisation remain separate work.
