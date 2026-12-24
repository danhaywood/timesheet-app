## Why

[24c.7c](../archive/2026-12-24-define-activity-recording-rules/proposal.md) preserves concurrent bookings and their creation origins, but Android still assumes one booking at a time when loading and editing a local day.
[24c.7d](../../planned-changes/README.md#android-and-web-synchronisation) lets someone see every booking, compare sources and correct a clash without losing another activity.

## What Changes

- Assign stable lanes to intersecting bookings, keeping isolated work full width and the project palette unchanged.
- Prioritise Android captures in Local, show other bookings as narrow project-coloured bars and open the selected activity in the existing editor.
- Share width evenly across lanes in read-only Server and retain the date, zoom and scroll position across switches.
- Identify overlaps visually and accessibly, with a chooser for crowded targets and a warning separate from pending edits.
- Load valid overlapping days and allow corrections in stages while preventing any individual clash from growing or appearing.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `daily-timeline` defines lane placement, selection and safe local edits.
- `local-timesheet-storage` preserves concurrent records and checks complete day transitions atomically.
- `android-week-preview` presents concurrent bookings for read-only inspection using the shared layout.

## Impact

Changes affect Android Compose, day validation, Room repository checks and Android tests.
Use existing origin, policy and identity fields and exercise replicated local days with fixtures.
The server preview stays isolated from Room.
Web layout belongs to 24c.7e and live replication to 24d.
This change leaves the API, database schema and reporting rules intact.
