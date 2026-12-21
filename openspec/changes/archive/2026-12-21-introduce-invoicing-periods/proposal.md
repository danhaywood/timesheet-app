## Why

[Activity 20](../../../planned-changes/README.md) gives DSP and ECP a common way to select the work covered by an invoice, including the December work DSP invoices in January.
An operator should be able to paste a full timesheet into either part of December without importing the other part or resolving unrelated conflicts.

## What Changes

- Introduce a persistent `InvoicingPeriod` with a client, label and inclusive start and end dates.
- Default to a calendar month and support custom dates, including a different December cutoff each year.
- Reject overlapping periods for the same client on creation and amendment, including concurrent changes.
  Allow adjacent periods and the same dates for different clients.
- Show each period's activities across owners and projects, selected by client and working date.
- **BREAKING** Require a DSP period for Seb's import and launch it from the period in Causeway.
  Keep Seb, TDA2 and the existing ticket and conflict rules.
- Flag dated rows outside the period separately and ignore them before checking booking details or matching existing days.
  Block unreadable dates and invalidate stale previews.

## Capabilities

### New Capabilities

- `invoicing-periods` covers authenticated period management, exclusive coverage within each client and selection of work for reporting.

### Modified Capabilities

- `seb-dsp-timesheet-import` binds the preview, per-day decisions and confirmation to a selected DSP period.

## Impact

The backend gains a JPA entity, Causeway actions and layout, period-aware import processing, demo fixtures, tests and operator guidance.
Existing bookings retain their identities and dates.
[Andi's ECP import](../../../planned-changes/import-andi-ecp-timesheets/proposal.md) follows in Activity 21.
The [ECP chart](../../../planned-changes/export-ecp-pivot-chart/proposal.md) and [DSP approval note](../../../planned-changes/draft-dsp-approval-note/proposal.md) will use the same periods in Activities 25 and 26.
Android, the shared sync contract, invoice issuance and persistent import staging are outside this change.
