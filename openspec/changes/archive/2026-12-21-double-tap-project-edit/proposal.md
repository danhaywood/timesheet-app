## Why

Opening a project from the palette currently requires holding a tile.
A double tap should open it directly even when a time range is selected.

## What Changes

- Double-tap the same Android palette project to edit it.
- Keep single-tap assignment, accessible editing, scrolling and drag-to-book.
- Ignore stationary holds on editable tiles.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `project-management` changes how an operator opens the project editor.

## Impact

Android palette gesture handling and Compose tests change.
Storage, sync, sample mode and timeline entry gestures stay unchanged.
