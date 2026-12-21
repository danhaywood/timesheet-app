## Why

DSP needs hours per work item before export, but operators can capture work with amounts outstanding.
Calculating each share by hand is error-prone because Dan books quarter hours and Seb books hundredths of an hour.

## What Changes

- Offer an explicit Wicket action to assign all booked hours to a sole linked ticket or split them equally across multiple links.
- Give spare whole increments to tickets in ascending textual ticket-number order.
- Explain infeasible splits and preserve the draft, including any amounts already entered.
- Preserve manual edits and clearing without unlinking, and keep discrepancies visible after changes to the booking or its tickets.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `timesheet-domain` gains assisted allocation on an activity while retaining deferred export checks and working-day concurrency protection.

## Impact

Activity 17 on the [roadmap](../../planned-changes/README.md) affects the Causeway timesheet module, its Wicket actions and backend tests.
The same domain operation will be available to the future Compose editor.
No schema, dependency, Android, sync contract or export changes are needed.
The reconciliation screen and slider remain separate work.
