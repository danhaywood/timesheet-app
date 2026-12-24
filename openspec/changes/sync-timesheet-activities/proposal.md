## Why

[24d.2](../../planned-changes/sync-android-edits/proposal.md#24d2-activities-and-concurrent-edits) brings Dan’s saved bookings into the working Android timeline and sends offline edits back to the web.
A lost reply, an intervening correction or two genuine bookings at the same time must never silently erase work.

## What Changes

- Extend **Sync catalogue** in Local to a single **Sync** action covering the full catalogue and activities across all dates.
  Reuse the [catalogue exchange](../archive/2026-12-24-enable-mobile-catalogue-writes/design.md) and [five frontend stages](design.md#reuse-the-five-catalogue-stages).
- Extend the 24d.1d.3 delivery tracker so a ticket and booking saved together count once until every part is acknowledged or resolved.
- Add private GraphQL snapshot, incremental read and conditional day write operations with explicit activity write permission, deletion markers and durable receipts.
- Merge by activity UUID against the last agreed values, keeping independent changes and treating intervals and paired adjustments atomically.
- **BREAKING** Replace manual resolution of concurrent mobile deletion versus web correction with automatic web precedence in both directions and a visible history of overridden phone edits.
  Structural conflicts still require review.
- Keep different overlapping bookings and report their clash independently of delivery.
  Preserve read-only Server preview, ordinary editor safeguards and offline capture.

## Capabilities

### New Capabilities

- `mobile-activity-sync` covers manual orchestration, consistent replication, local recovery and override history.

### Modified Capabilities

- `mobile-authentication` extends the exact operation allowlist and separates activity writes from catalogue grants.
- `timesheet-sync-contract` specifies atomic merge outcomes, activity page and command fixtures, and web precedence for competing edits.
- `pending-edits` supports real activity delivery and recorded resolutions alongside simulated delivery.

## Impact

The backend worktree owns the protocol, Causeway domain and GraphQL changes, Flyway migrations, shared Kotlin activity codecs and merge examples.
Android integration extends Room and the existing Local action after 24d.1d.5 lands.
Leave the parallel Android Studio change in charge of catalogue reconciliation and its UI.
Complete [24c.7e](../../planned-changes/show-web-overlaps/proposal.md) and exercise both editors with shared overlapping fixtures before enabling activity uploads.
Catalogue uploads can proceed independently.
Background execution and scheduling remain in 24e.
