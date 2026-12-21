## Why

Seb supplies hours against individual DSP tickets, while Andi supplies actual start and end times for one ECP project and ticket.
The backend currently gives both owners a 0.01 h increment, which accepts invalid durations for Seb and puts Andi's clock times on a 36-second grid.

## What Changes

An operator will be able to record and correct the following bookings in Wicket before spreadsheet imports are available.

| Owner | Example input | Expected result |
| --- | --- | --- |
| Dan | 09:00–09:45 | Keep the existing 15-minute grid and overlap checks. |
| Seb | 1.50 h against a DSP ticket | Retain the full amount without a start time and reject 1.25 h. |
| Andi | 05:55–09:30 against the configured ECP project and ticket | Preserve both times and all 215 minutes, reporting 3.58 h for this entry alone. |

- Configure booking precision per owner independently of decimal reporting.
- Sum Andi's exact minutes before rounding each requested total to the nearest 0.01 h.
- Keep existing manual ticket allocation and deferred DSP checks.
  Neither spreadsheet requires an equal split.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `timesheet-domain` applies the owner's booking rules to entry, correction, ticket amounts and totals.

## Impact

[Activity 17](../../../planned-changes/README.md) covers the Causeway domain, persistence, starter data, Wicket actions, tests and backend documentation.
[Activity 19](../../../planned-changes/import-subcontractor-timesheets/proposal.md) handles parsing and project and ticket mapping.
Compose, Android, sync, export files and automated ticket splitting are outside this change.
