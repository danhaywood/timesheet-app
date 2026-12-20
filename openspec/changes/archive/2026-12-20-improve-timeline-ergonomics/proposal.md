# Activity 9 — Refine touch and accessibility

[Roadmap](../../../planned-changes/README.md)

## Why

On the Pixel, separate navigation and zoom rows leave less room to see the working day, and correcting both ends of an activity takes several precise gestures.
A single editor save and repeatable Undo make it easier to correct a day and recover from mistakes.

## What Changes

- Combine Previous, the tappable date, Next, −, the zoom slider and + on one row in standard Pixel portrait.
  Keep Today, the percentage and reset within reach and allow wrapping for larger text.
- **BREAKING** Replace the 50%–300% range with 25%–150% across slider, buttons and pinch.
  Keep 100% as the default and preserve the selected scale across days.
- Make short entries identifiable and selectable even when a quarter-hour is too small for a full label.
  Provide labelled touch and TalkBack alternatives to precision dragging.
- Widen the activity editor slightly so all eight ECP project names fit in full on one line each on the Pixel.
- Add a two-handle time slider to the detail editor alongside project and notes.
  Use the gap between neighbours, extending two hours on each open side within 05:00–24:00.
  Show start, end and duration and save the whole draft as one edit.
- Let Undo reverse successive saved edits on the current day, including shared boundaries.
  Keep history through screen recreation and clear it on changing day or restarting the process.
- **BREAKING** Delete with one tap in the editor and recover the original saved activity through Undo.

## Capabilities

### New Capabilities

All changes extend existing capabilities.

### Modified Capabilities

- `daily-timeline` covers navigation, zoom, accessible selection, editing, deletion and multi-step Undo.
- `local-timesheet-storage` covers atomic editor changes, deletion and reliable recovery of successive Undo steps.

## Impact

This affects the Android Compose timeline, editor, session state, automated tests and device verification guide.
No database migration, backend or sync changes are required.
Ticket tagging and activity archiving remain separate roadmap items.

## Pixel trial

At 25% open a short entry, switch days and reset zoom.
Extend 10:00–11:00 to 09:45–11:30 between 09:30 and 12:00, edit the note and save.
One Undo should restore the times and note.
On an empty day create, extend, annotate and delete an activity, then undo four times and verify the day is empty after restart.
