## Context

The existing screen draws a single lane using `TimeAxis.y`, a scroll offset and rounded quarter-hour boundaries.
The [emulator observations](../../../docs/android-agent-workflow.md) measured the shortest card at 52 px in Overview and 126 px in Detail.
Both scales need to support editing, and the user has confirmed that dragging vertically on a card scrolls the current app.

## Goals / Non-Goals

Support one deliberate edit at a time with a preview, a predictable release and a safe way to cancel.
Retain the sample data on initial launch and keep all changes local to this prototype session.
Defer automatic edge scrolling, undo, multi-entry changes, new days and durable storage.

## Decisions

### Keep the day separate from the drag

Seed a screen-level in-memory state holder from `SampleDay.entries` once and pass the current entries and edit callbacks to the grid.
Use a stable local identifier per allocation because the existing start minute changes during moves and resizes.
Give each new entry its own identifier, even when a deleted time is reused.
Keep the entries in chronological order and expose the committed state to tests without a production debug interface.
Use simple Kotlin operations for creating, moving, resizing, updating details and deleting.
Keep selection, editor drafts and pointer previews separate from committed entries.
A scale change or recomposition must not reseed the day.
Keep the Sample day label visible and make the temporary nature of edits clear.

### Show core hours within the editable day

Use minutes 300 through 1440 for the day boundaries and display the end as 24:00.
Open at 06:00 with the hour label fully visible and keep 05:00 accessible by scrolling.
Lightly shade the grid before 06:00 and from 19:00 in both scales.
Apply the same editing rules on either side of these visual boundaries.

### Separate scrolling from editing

| Input | Response |
| --- | --- |
| Vertical swipe on the grid or a card before long press | Scroll normally, dismiss selection and suppress tap |
| Drag a palette row towards the lane | Preview a new allocation in the quarter-hour under the pointer |
| Tap a card | Open a Material 3 editor for project and optional description |
| Hold a card, then drag | Select and move the card while preserving the point where it was grabbed |
| Hold a card and release without moving | Keep the selection and expose top and bottom handles |
| Drag a visible handle | Adjust just that endpoint |
| Tap empty space or press Back while selected | Dismiss selection |

Prefer a horizontal drag threshold leaving the palette so a vertical swipe can scroll the project list on short screens.
After an edit gesture wins, consume its movement until release or cancellation.
Display the handles at opposite horizontal ends of the selected card, with separate hit regions even for a 15-minute card.
Keep a clear area for scrolling and give the handles distinct accessibility labels.
While held, highlight the source card and replace its time range with “↕ Move” where space permits.
Show “Drag to move · Release to resize” above the grid until a preview takes over.
Hide resize handles during the hold and restore them on release.
Use local Compose gesture handling and an overlay shared by the lane and palette.
A system drag payload would add complexity for a gesture confined to one screen.

### Translate pointers using the drawn boundaries

Convert a pointer to the lane's coordinate system using measured positions and the current scroll offset once.
Use the same rounded boundaries as the grid at the current density.
For creation, choose the slot containing the pointer, including its start and excluding its end.
This lets a drop anywhere inside a narrow gap select that gap.
For moves and resizes, apply vertical displacement to the original grabbed boundary, then snap to the closest drawn quarter-hour, breaking ties towards the later time.
Preserve the original duration on moves and keep the opposite endpoint fixed on resize.
Keep the viewport still during a drag and allow the user to scroll before starting or use Overview for longer moves.
Discard transient gestures on interruption or a change of scale.

### Validate before changing the day

Show the proposed interval and a readable time label away from the finger.
Explain invalid placements in text, including the conflicting project or the violated limit.
Check the same rules at preview and commit.
Require aligned endpoints within 05:00–24:00 and a duration of at least 15 minutes.
Two intervals overlap exactly when each starts before the other ends.
Exclude only the edited identifier from collision checks.
Check the final destination, allowing movement past occupied time to a free slot.
Release outside the lane or cancellation discards the preview.
A failed edit leaves the original interval and neighbours intact.
Save project and description together, allow an empty description and require explicit confirmation for deletion while undo is unavailable.

## Risks / Trade-offs

- The gaps between sample entries are single slots → demonstrate the conflict at 12:30 first, shorten Domestic to 12:45–13:00 using its upper handle, then extend the new Alpha entry to 12:45 using its lower handle.
- Semantic scrolling can miss touch conflicts → inject actual down, move, hold, release and cancel events over measured card and palette bounds on the emulator.
- A test that reads only labels can miss duplicate entries → assert identity, count and times in state as well as displayed semantics and a fresh screenshot.
- Small handles may be difficult to use in Overview → check both scales and document any remaining difficulty on the reference emulator.
