## Why

[24c.7c](../../../planned-changes/README.md#android-and-web-synchronisation) prepares both editors for independently captured bookings that can overlap after replication.
Today a valid clash can invalidate a whole week, Dan can receive unplaced work and the Android timeline cannot identify which activities originated on the phone.

## What Changes

- **BREAKING** Require `TimesheetOwner.recordsTimes` independently of precision, with timed bookings for Dan and Andi and duration-only bookings for Seb.
- **BREAKING** Persist immutable `Activity.origin` as `ANDROID`, `WEB` or `IMPORT` and require both new fields throughout the weekly exchange.
- Preserve individually valid overlapping activities during replication and reads while preventing manual edits from introducing or worsening overlaps.
- Expose provisional warnings and exact totals, and block final reporting for affected work independently of ticket checks.
- Exercise replication with fixtures before enabling mobile writes.

## Capabilities

### New Capabilities

- `overlap-reporting` defines clash detection, time totals and finalisation checks across reporting filters.

### Modified Capabilities

- `timesheet-domain` governs owner policy, creation origin, entry safeguards and ticket readiness.
- `timesheet-sync-contract` distinguishes replication from manual entry and revises the canonical week.
- `timesheet-web-api` projects the new fields and protects interactive writes.
- `shared-week-dtos` accepts overlapping intervals and validates policy and origin.
- `weekly-web-timeline` preserves the new values on connected reads.
- `android-week-mapping` preserves origins and timed bookings in the isolated preview.
- `android-week-preview` distinguishes early timed work from invalid missing times.
- `local-timesheet-storage` records Android creation origin and enforces timed capture.

## Impact

Coordinate Causeway persistence, Wicket, imports, GraphQL allowlists and fixtures, Kotlin generation, both consumers and Room.
[Android lanes](../../../planned-changes/show-android-overlaps/proposal.md) and [web lanes](../../../planned-changes/show-web-overlaps/proposal.md) follow separately.
[24d](../../../planned-changes/sync-android-edits/proposal.md) owns clean initialisation, PostgreSQL coordination, uploads and web-wins reconciliation.
