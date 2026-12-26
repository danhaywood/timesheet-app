## Why

[24d.1d.2](../archive/2026-12-26-sync-android-catalogue/proposal.md) can publish a ticket while its booking still waits on the phone.
24d.2b lets Dan capture time offline and pick up web corrections across all dates through the same **Sync** action.

## What Changes

- Extend Local **Sync** to download activity history and publish authorised offline bookings across dates.
  Preserve independent Server preview and catalogue delivery when activity uploads are disabled.
- Track a mixed ticket and booking save as one pending edit, resuming only unfinished parts after interruption or upgrade.
- Merge independent edits, prefer web corrections for incompatible changes to the same booking and retain displaced phone values in offline history.
- Keep distinct overlapping bookings accessible and show reporting warnings separately from outstanding deliveries.
- Exercise the same overlap in Android and the web editor before enabling activity uploads.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `android-catalogue-refresh` extends the Local action and its result summary beyond catalogue-only operation.
- `mobile-activity-sync` adds manual Android exchange, transactional downloads, recovery and visible reconciliation outcomes.
- `pending-edits` extends real delivery to booking parts while isolating simulated acknowledgements.

## Impact

Extend Android Room 17, the private transport, delivery tracker, Local timeline and correction history.
Reuse the [24d.2a backend](../archive/2026-12-24-sync-timesheet-activities/proposal.md), [activity protocol](../../../contract/activity-sync.md) and shared Kotlin comparison.
Use the archived 24c.7e web editor from main for the [two-editor rehearsal](manual-tests.md#mt-6-overlap-readiness-and-reporting).
Activity writes require a separate Wicket grant.
Background scheduling remains in 24e.
