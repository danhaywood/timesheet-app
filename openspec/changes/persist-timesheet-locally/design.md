## Context

`DailyTimeline` remembers a `TimelineDay` initialised from `SampleDay.entries`.
`Allocation` already carries a UUID, but `Project` is an enum and a fresh process rebuilds the sample.
The [editing design](../archive/2026-12-20-streamline-timeline-editing/design.md) introduced paired edits and a single previous snapshot.
Today, saves and deletes publish directly to Compose and Undo bypasses the commit method.
All three paths must agree about when an edit has succeeded.

## Goals / Non-Goals

Make offline storage authoritative for completed edits while keeping previews responsive and preserving existing editing gestures.
Keep a deterministic sample for tests.
Defer project administration, overnight splitting, totals, undo across process death, server IDs and sync conflict resolution.

## Decisions

### Open today and isolate demonstrations

Normal launch resolves the device’s current local date through an injectable clock and zone.
Display the full date with an on-device status in place of the sample badge and temporary-edit hint.
Keep 06:00 at the top, 100% zoom and the right-hand palette on a fresh launch.
Supply an explicit debug-only sample launch to MainActivity with its own in-memory day and no connection to the real repository.
Use that fixture for previews and existing gesture tests.
The sample stays separate even when the device date matches the fixture.

### Persist two kinds of record

Use a single app-private Room database and a repository exposing a Flow of consistent day snapshots with projects and ordered allocations.
Collect the active date in a lifecycle-aware screen state holder.
A file of serialised screen state would couple storage to Compose and require custom integrity and migration handling.
Room adds build tooling, but fits the related records, paired transactions and date queries.
Verify compiler and KSP compatibility with the existing Android Gradle and Kotlin configuration before pinning versions in the catalogue.

| Record | Fields and constraints |
| --- | --- |
| Project | Client UUID primary key, display name, colour and palette order |
| Allocation | Client UUID primary key, project UUID foreign key, local date, start minute, exclusive end minute and description |

Index allocations by date and start minute and index the project reference.
Give the six initial projects fixed, locally generated UUID constants and seed them once at database creation.
Keep display names, colours and order as data so a later rename cannot change identity.
Reuse the UUID created for a new allocation through retries, moves, corrections and undo.
Keep colour conversion at the UI boundary.
Read by date in chronological order, including days with no entries.

### Preserve the day the user recorded

Store a calendar date and wall-clock minutes, with 05:00 equal to 300 and 24:00 equal to 1440 on that same date.
Keep 15-minute intervals and the existing non-overlap rules.
Travel and daylight-saving changes never shift a saved interval or reinterpret it as elapsed UTC time.
The grid represents one occurrence of each wall-clock slot.
A fresh launch opens the current local date.
On resume, midnight or a time-zone change, refresh the meaning of Today while keeping the selected calendar date visible.
Bind every write to the date captured for the displayed day.

### Browse and edit one day at a time

Put labelled Previous and Next controls beside the displayed date and provide a Today shortcut.
Tapping the date opens an offline date picker initialised to the selected day.
Use calendar arithmetic across month and year boundaries and daylight-saving changes, and preserve the exact calendar date picked regardless of zone.
Allow movement in either direction, including through empty days.
Keep the debug sample fixed to its fixture date.

Keep the selected date through activity recreation.
Selecting the same date or cancelling the picker preserves the current selection and Undo.
On a real date change clear the range, handles, messages and Undo while preserving zoom, visible time and palette position.
Require the user to finish or cancel an editor or active gesture before navigating.
Disable date changes during a write and while a failed edit awaits Retry or Discard.

Switch the repository subscription with the selected date and ignore obsolete emissions.
While loading, hide the previous day’s entries and prevent edits until a snapshot for the displayed date arrives.
Treat an empty result as an editable blank grid and a read failure as an error.
Browsing alone creates no records.
The [totals proposal](../../planned-changes/navigate-and-summarise-days/proposal.md) will use this same date selection.

### Commit once and publish only committed data

1. Keep gesture previews, range selection and editor drafts outside storage.
2. Submit a completed edit with its date, original snapshot and proposed changes to one serial writer.
   Reject further mutations while saving and keep scrolling and zoom available.
3. Inside a transaction read the affected date, reject a stale baseline, apply the operation and validate the resulting ordered day using the existing timeline rules.
   Write only the affected rows and commit both halves of a handover together.
4. Use the committed snapshot for display and the previous successful snapshot for one Undo.
   Coordinate transaction completion with observed data so a delayed emission cannot replace a newer day or create another undo step.
5. Run Undo through the same transaction path and consume it only on success.
   Retain the session snapshot through configuration changes and clear it on a fresh process or date switch.

A pending edit is never labelled saved.
On a known rollback retain the last committed state, undo opportunity and attempted edit with Retry and Discard actions.
If the baseline changed or commit outcome is uncertain, reread before allowing another write and reconcile by identity.
A read failure shows an error and retry action with editing disabled.
Never initialise an empty day in response to a failed read.

## Risks / Trade-offs

- A process can stop during a write.
  Reopening must show either the complete old state or the complete new state.
- The existing manifest enables backup.
  Exclude timesheet database files from cloud backup and device transfer for this local-only change and explain that clearing app data or uninstalling can lose work.
- Reinstalling or clearing test data may destroy a real timesheet.
  Run destructive storage tests only against isolated test databases on the emulator and use in-place upgrades on a personal phone.

## Migration Plan

Create and export schema version 1 on first normal use and retain it in version control for migration testing.
An upgrade from the prototype starts with projects only because there is no prior durable day.
Do not import sample allocations or use destructive fallback when opening a database fails.
Keep the application ID and existing build entry points unchanged.
