# Simplify the Android palette and activity editor

[Activity 11 on the roadmap](../../../planned-changes/README.md)

## Why

The Pixel trial showed that one right-hand palette is enough and that listing every project pushes notes out of reach in the activity editor.
Repeated Undo also makes it easy to go back one step too far.

## What Changes

- **BREAKING** Remove the bottom palette and its position button in normal and sample modes.
- Give the right-hand palette taller, closely spaced cells with project-colour backgrounds and legible names.
- Replace the Undo text button with adjacent, labelled Undo and Redo icons.
- Allow repeated Redo on the current day until a different edit commits or the session ends.
- Replace the editor’s project chips with one drop-down showing the chosen project, leaving space for notes and future tickets.
- Tap a pending slot or the last selected endpoint again to cancel, alongside Cancel and Back.
- Keep the time slider, one-tap deletion and combined Save behaviour.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `daily-timeline` covers the right-hand palette, editor drop-down and accessible two-way history.
- `local-timesheet-storage` commits each Redo atomically and handles uncertain saves without advancing history twice.
- `monthly-totals` reflects committed Redo steps and preserves both histories while reviewing totals.

## Impact

The change affects Android Compose controls, timeline gestures, session history, local save coordination, tests and the Android verification guide.
Existing installations keep their data without a Room migration.
Ticket selection remains in [Activity 12](../../../planned-changes/tag-activities-with-tickets/proposal.md) and the pending edit count remains in [Activity 17](../../../planned-changes/synchronise-timesheets/proposal.md).

## Pixel trial

Scroll to the last project, drag it onto the grid and open the new entry.
Change its project, times and notes together, save and delete it.
Undo twice, redo twice, then undo once and save a different note to check that Redo becomes unavailable.
