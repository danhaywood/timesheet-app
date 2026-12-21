## Context

One pointer handler arbitrates scrolling, palette drags and timeline edits.
A project tap currently saves a selected range on release.

## Goals / Non-Goals

Distinguish editing from assignment before any write.
Retain the existing accessibility actions, sample behaviour and timeline gestures.

## Decisions

Keep the first short tap in the existing handler while waiting for a second down within the platform double-tap window.
Only two short taps on the same tile open the editor.
Defer single-tap assignment for editable projects and check the original range is still selected.
An independent tile detector would compete with scrolling and dragging.

## Risks / Trade-offs

Single taps with a selection incur one double-tap timeout.
Scope the wait to the current gesture handler so changing days cancels it.
Check interrupted presses, drag and scroll on an emulator.

## Migration Plan

No data migration is needed.

## Open Questions

None.
