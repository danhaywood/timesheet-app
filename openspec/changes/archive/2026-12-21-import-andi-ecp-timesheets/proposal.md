## Why

[Activity 21](../../../planned-changes/README.md) lets an operator record Andi's ECP timesheet without retyping each interval or asking Andi to sign in.
Keeping the original times visible lets the operator reconcile adjustments without accumulating rounding errors.

## What Changes

- Offer **Import Andi** on ECP invoicing periods and link the import view back to its period.
- Book all imported activities to Andi on ECP's `BA-CM (MAINT)` project without a ticket or destination picker.
- Paste columns A–P into the Causeway view model to review Date, From, To, Duration and Activity.
  Use column P as the notes on each new activity and ignore any later columns.
  A–D remains available for pasting times alone.
- Flag and ignore dated rows outside the period and identify invalid rows by line.
  Warn when Duration differs from From and To and use the elapsed time without requiring a correction.
- Automatically trim a one-minute overlap between consecutive pasted intervals by ending the earlier interval at the later start.
  Show the adjustment and block larger overlaps or duplicates.
- Skip exact repeats and resolve differing days individually with Replace, Append or Skip while protecting unrelated work and preventing overlaps.
- Save each accepted interval as a separate timed activity.
  Sum minutes before reporting decimal hours.

On 29 April 2026, 05:55–09:30 and 09:50–11:59 contribute 215 and 129 minutes.
The operator should see 344 minutes (5.73 h), two activities and no ticket links, with the 20-minute gap intact.

## April workbook check

Copy Sheet1 A1:P58 from [Andi's April workbook](ahuber-apr2026.xlsx), excluding the subtotal in row 59.
The 57 intervals across 23 dates total 5,827 supplied minutes (97.12 h).
Every duration matches its endpoints, but two pairs overlap by one minute.
Automatically trim the earlier intervals on 2 and 8 April and show the adjusted total of 5,825 minutes (97.08 h) before confirmation.

## Capabilities

### New Capabilities

- `andi-ecp-timesheet-import` covers period selection, pasted interval validation, review, conflict resolution and atomic confirmation for Andi.

### Modified Capabilities

- [Invoicing periods](../../../specs/invoicing-periods/spec.md) can be created directly from a client or by navigating beyond an outer month boundary.

This change uses the existing [owner booking](../../../specs/timesheet-domain/spec.md) rules.

## Impact

The change affects the backend Causeway webapp, its tests and operator documentation.
ECP already permits activities without tickets.
Seb's DSP import, the weekly editor API, Android and the later ECP PivotChart remain unchanged.
