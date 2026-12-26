## Why

The connected weekly editor can load overlapping bookings but draws them across the same space, so one can hide another.
Operators need to see and correct each booking before Android activity uploads can be enabled safely.

## What Changes

- Show simultaneous timed bookings side by side and provide a keyboard-accessible list for every activity, including very short or identical entries.
- Respect owner recording policy and show creation origin while preserving UUIDs, exact durations and ticket links during time corrections.
- Show the affected intervals and provisional booked, distinct and excess time with separate warnings for ticket allocation.
- Allow unchanged or reduced pairwise clashes and reject new or enlarged ones, keeping the draft available for correction.
- Offer atomic boundary moves only for an unambiguous adjacent pair.
- Provide a reproducible cross-client example for web verification and the later two-editor rehearsal.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `weekly-web-timeline` adds independent access to overlapping entries, provisional reporting feedback and safe correction in the connected editor.

## Impact

[24c.7e](../../planned-changes/README.md#android-and-web-synchronisation) changes the Compose web editor and its tests.
Reuse the existing weekly read, Save commands, [recording rules](../archive/2026-12-24-define-activity-recording-rules/design.md) and backend reporting checks.
Keep the standalone preview, Android app, schema, migrations and deployment permissions unchanged.
[24d.2b](../../planned-changes/sync-android-activities/proposal.md) owns the two-editor rehearsal before enabling activity uploads.
Catalogue delivery remains independent.
