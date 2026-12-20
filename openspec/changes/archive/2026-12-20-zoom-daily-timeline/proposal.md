# Activity 3a — Zoom the daily timeline

## Why

On a Pixel 6, Overview and Detail felt too similar to make switching worthwhile.
Before comparing editing techniques in Activity 4, let people enlarge the quarter-hour they want to edit and zoom back out to check the surrounding day.

## What Changes

- Replace the two modes with continuous vertical pinch zoom and visible minus and plus controls showing the current percentage.
- Keep the time under the pinch centre in place, use the viewport centre for buttons and reset to 100% by double-tapping the time axis.
- Keep the header, project palette and text at their normal size while the grid and allocation heights change together.
- Preserve in-session edits, gaps, 15-minute snapping and overlap checks at every zoom level.
- Compare the same morning at different zoom levels on the emulator and evaluate finger placement on the Pixel 6.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `daily-timeline` replaces fixed scales and top-edge anchoring with continuous zoom and defines how it interacts with editing.
- `android-agent-workflow` replaces the Overview and Detail screenshot check with a repeatable zoom comparison.

## Impact

The Android Compose screen, time axis, gesture handling, tests and [emulator guide](../../../../docs/android-agent-workflow.md) change together.
The [roadmap](../../../planned-changes/README.md) keeps Activity 4 focused on editing techniques.
No backend, data model, persistence or new library is required.
