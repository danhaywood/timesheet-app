## Context
The working screen clears its day while Room loads another date.
Its placeholder has no projects, and the zoom controller lives only in memory.
Pointer events alone cannot scroll while a finger holds still.

## Goals / Non-Goals
Keep paging stable, restore scale and allow a continuous drag beyond the viewport.
Keep the sample isolated and the existing time, history and sync rules intact.

## Decisions
- Format compact dates with UK weekday abbreviations and retain the full accessible date.
- Populate the disabled loading placeholder from the last catalogue, keeping the palette scroll state and leaving allocations empty.
- Restore a bounded device preference when creating a working viewport, with retained viewport state taking priority.
- Drive edge scrolling on frames during existing allocation drags, including shared boundaries.
  Recompute previews from finger travel plus actual scroll displacement so clamping cannot introduce drift.
- Clear handles after valid resizing while retaining the shortcut from creation into resizing.

## Risks / Trade-offs
A broad edge zone can cause accidental changes.
Use a narrow band inside the grid and stop immediately on exit, cancellation or release.
Reuse validation on every preview and save only on release.
