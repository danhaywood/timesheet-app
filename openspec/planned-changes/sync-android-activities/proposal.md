## Why

24d.2b brings saved bookings into the Android timeline and delivers offline edits through the [24d.2a backend and shared contract](../../changes/archive/2026-12-24-sync-timesheet-activities/proposal.md).

## What Changes

- Extend the existing Local **Sync** action to cover the full catalogue and activities across all dates.
  Reuse the [catalogue exchange](../../changes/archive/2026-12-24-enable-mobile-catalogue-writes/design.md) and [catalogue sync on Android](design.md#reuse-catalogue-sync).
- Extend the 24d.1d.2 delivery tracker so a ticket and booking saved together count once until every part is acknowledged or resolved.
- Use the shared comparison and receipts to reconcile bookings, keeping an inspectable history of displaced edits including both deletion races.
- Keep overlapping bookings independently editable and distinguish reporting warnings from pending deliveries.

## Capabilities

### Modified Capabilities

- `mobile-activity-sync` adds manual exchange, transactional downloads, recovery and visible reconciliation outcomes.
- `pending-edits` adds real activity delivery alongside isolated simulated delivery.

## Impact

Extend Room and the existing Local action after 24d.1d.2.
Retain the original task and manual test numbers for traceability.
Complete [24c.7e](../../changes/archive/2026-12-26-show-web-overlaps/proposal.md) and exercise both editors before enabling activity uploads.
Catalogue uploads remain independent.
Scheduling remains in 24e.
