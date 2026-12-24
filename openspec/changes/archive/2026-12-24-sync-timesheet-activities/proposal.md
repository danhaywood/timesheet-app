## Why

24d.2a gives the verified owner a reliable way to exchange bookings across all dates.
A lost reply or a concurrent web correction must never silently erase work.

## What Changes

- Add private GraphQL snapshot, incremental read and conditional day write operations with explicit activity write permission, deletion markers and durable receipts.
- Merge by activity UUID against the last agreed values, keeping independent changes and treating intervals and paired adjustments atomically.
- **BREAKING** Replace manual resolution of concurrent mobile deletion versus web correction with automatic web precedence in both directions and explicit comparison outcomes for overridden phone edits.
  Structural conflicts still require review.
- Preserve distinct overlapping bookings during replication and retain normal manual editing safeguards.

## Capabilities

### New Capabilities

- `mobile-activity-sync` defines owner history, guarded day replication, durable receipts and deployment prerequisites.

### Modified Capabilities

- `mobile-authentication` extends the exact operation allowlist and separates activity writes from catalogue grants.
- `timesheet-sync-contract` specifies atomic merge outcomes, activity page and command fixtures, and web precedence for competing edits.

## Impact

The backend owns the protocol, Causeway domain and GraphQL changes, Flyway migrations, shared Kotlin codecs and comparison rules.
[24d.2b](../../../planned-changes/sync-android-activities/proposal.md) owns Android integration and end-to-end acceptance after 24d.1d.5.
Keep activity writes disabled until [24c.7e](../../../planned-changes/show-web-overlaps/proposal.md) and the shared overlap rehearsal in 24d.2b are complete.
Catalogue uploads remain independent.
