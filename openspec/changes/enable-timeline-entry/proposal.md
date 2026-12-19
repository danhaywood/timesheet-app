## Why

The sample timeline shows when work happened, but the user cannot yet record a remembered task or correct its placement.
The next experiment is whether direct manipulation on a phone can make those edits quick while keeping ordinary scrolling reliable.

## What Changes

- Allow entries from 05:00 to midnight, opening at 06:00 and lightly shading time outside 06:00–19:00.
- Drag a project from the right-hand palette into the timeline to create a 15-minute allocation.
- Long-press an allocation to highlight it, then drag to move it or release to reveal resize handles.
- Show snapped times before release and reject conflicts without changing existing work.
- Tap an allocation to edit its project or description, or explicitly delete it.
- Keep edits in memory across scrolling and scale changes on the existing sample day.
- Exercise touch gestures on the emulator and compare the rendered timeline with the underlying state.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `daily-timeline` gains direct editing and distinguishes the initial sample data from the user's subsequent edits.

## Impact

The change affects the Compose timeline, its in-memory data, time-axis calculations, JVM tests, connected tests and emulator guide in this repository.
The initial date, eight entries, six projects and both display scales remain available offline.
Range selection, filling a gap, moving a shared boundary and undo belong to `streamline-timeline-editing`.
Persistence, navigation, voice and synchronization remain separate changes.
