# Adopt generated read models in Compose Web

[Activity 24c.4](../../../planned-changes/README.md) · [Mobile sync plan](../../../planned-changes/synchronise-timesheets/proposal.md) · Completed on `backend`

## Why

The connected browser still extracts a JSON string containing both owner choices and a week of bookings.
[24c.3](../2026-12-22-introduce-shared-kotlin-dtos/proposal.md) now provides validated Apollo reads and explicit Save codecs that can preserve exact revisions from display through conflict resolution.

## What Changes

- **BREAKING** Retire the string-based Week operation and serve authorised owner choices separately from TypedWeek.
- Load ConnectedWeek from the generated request and original response bytes, rejecting incomplete, mismatched or stale results.
- Preserve draft bases, patch intent and retry identity across the browser and DayEdits.
- Correct projects and transfer ticket links atomically, and check persisted references across weeks before deleting tickets.
- Update the operation policy, GraphiQL examples, schema checks and integration tests together.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `timesheet-web-api` replaces the transitional read and enforces atomic corrections and reference checks.
- `weekly-web-timeline` uses validated weeks and preserves editing intent through retries and conflicts.
- `shared-week-dtos` extends explicit Save commands with project corrections and same-day transfers.

## Impact

Deploy the connected Wasm bundle and Causeway application together.
Keep the standalone sample independent and preserve the generated weekly query and JVM consumer API for parallel Android work in 24c.5.
Mobile authentication and synchronisation remain separate.
