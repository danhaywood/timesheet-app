# Refine touch and accessibility

[Roadmap](../README.md) · Outline proposal

## Why

On the Pixel, the day pager and zoom slider take up two rows above the grid.
Sharing a row and allowing a more compressed view would make more of the day visible at once.

The detail editor already lets the user change a project or description.
It should also allow precise time adjustments and quick deletion with recovery through Undo.
When several corrections turn out to be wrong, the user needs to step back through them in reverse order.

## Proposed scope

### Combine day navigation and zoom

Put Previous, the tappable date and Next on the same row as the zoom slider and its − and + buttons.
Keep Today and the 100% reset accessible.
Set the zoom range to 25%–150% and use the same limits for the slider, buttons and pinch gesture.
Keep the selected zoom when switching days.

### Undo several timeline edits

Let the user tap Undo repeatedly to reverse successful allocation edits on the displayed day, newest first.
Treat a shared boundary adjustment as one step and a single editor save as one step even when it changes several fields.
Save each restored state atomically and remove the step only after the save succeeds.
Failed, cancelled and unchanged edits leave the history intact.
Disable Undo when the history is empty.

Keep the current session rules for history.
Preserve it across activity recreation, zoom, palette changes and project maintenance, and clear it when the user changes day or restarts the process.
Restore allocations by ID using current project names and colours, even if the project is now inactive.

### Delete in one action

Delete immediately when the user taps Delete in the detail editor, without a second confirmation.
On success close the editor and make Undo easy to find.
Undo restores the original identity, times, project and notes, ignoring unsaved changes in the editor.
If deletion fails, preserve the entry and Undo history and offer recovery.

### Adjust both times in the detail editor

Use a two-handle range slider for start and end alongside the project and notes.
Display both times and the duration as the user moves either handle.
Set the bounds when the editor opens and keep them fixed throughout that edit.

- The lower limit is the previous allocation’s end, or two hours before the original start if there is no previous allocation.
- The upper limit is the next allocation’s start, or two hours after the original end if there is no next allocation.
- Clamp each limit to 05:00–24:00 and snap to quarter-hours with at least 15 minutes between handles.
- Allow an endpoint to meet a neighbour without changing that neighbour.
  If the available span is exactly 15 minutes, show the fixed times and keep project and notes editable.

Provide labelled, independently adjustable start and end controls for TalkBack and precise adjustments on long ranges.
Save times, project and notes together as one validated edit and one Undo step.
Cancel discards the entire draft.
Recheck the neighbours on save and explain any conflict without overwriting work.

### Other touch improvements

Use observed friction to prioritise edge scrolling, handle sizes, palette placement and alternatives to dragging.
Include readable labels and cues independent of colour.

## Demonstration

On the Pixel in portrait, check that the date stays readable and the pager and slider are easy to operate independently on one row.
Zoom out to 25%, select a 15-minute entry and page to the next day without changing zoom.
Check the 150% upper limit and reset to 100%.

Open a 10:00–11:00 entry with a previous entry ending at 09:30 and a next entry starting at 12:00.
Check that the slider spans 09:30–12:00 and extend the entry to 09:45–11:30.
Save with a note, then undo once to restore both endpoints and the original note.
Repeat with no neighbours and check the slider spans 08:00–13:00.
Check each missing neighbour independently and try a 15-minute entry between touching neighbours with large text and TalkBack.
Delete once without confirmation, undo and verify the restored entry after restart.

On an empty day, create a 09:00–09:15 entry, extend it to 10:00, add a note and delete it.
Tap Undo four times.
The first tap restores the entry with its note, the second removes the note, the third restores the original 15 minutes and the fourth returns to the empty day.
Check that Undo is now disabled and that the day stays empty after restart.
