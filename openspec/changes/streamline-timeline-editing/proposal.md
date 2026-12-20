# Activity 4 — Speed up retrospective corrections

## Why

[Activity 3a](../archive/2026-12-20-zoom-daily-timeline/proposal.md) made it easier to see a short interval on the Pixel, but entering an hour still takes a precise drop followed by a resize.
When two projects meet, correcting their handover currently takes two separate edits.

## What Changes

- Tap a free quarter-hour, optionally tap the last free quarter-hour of a range, then tap a project to book the highlighted time.
- Offer **Fill gap** to select the whole empty interval between two entries, with the exact times visible before choosing a project.
- Let the user move a shared boundary in one gesture, previewing both entries and preserving their combined duration.
- Add **Undo** for the last successful edit, including both sides of a boundary change.
- Keep palette dragging and compare the existing right-hand palette with an optional bottom palette on the same zoomable grid.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `daily-timeline` adds range entry, explicit gap selection, shared boundary adjustment and single-step undo, and allows the project palette to switch position.

## Impact

Changes are confined to Android timeline state, gesture handling, Compose controls, tests and the [manual verification guide](../../../docs/android-agent-workflow.md).
The [roadmap](../../planned-changes/README.md) keeps durable storage, voice and synchronisation separate.
Use the same offline sample day to measure mis-taps and compare one-handed use before choosing a preferred layout.
