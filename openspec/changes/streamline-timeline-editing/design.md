## Context

The sample day has eight entries, an intentional break at 10:00 and Beta from 10:30 to 12:15.
`TimelineDay` stores an ordered list and validates a single candidate against its neighbours.
`TimelineGestures` handles card taps, holds, drags and interruption by a second finger.
`TimeAxis` already converts a pointer position into a slot at the current scroll and zoom.

## Goals / Non-Goals

Reduce the precision required for one-handed entry and correct adjacent times without temporarily losing work.
Keep existing drag, scroll, zoom, editor, delete and independent resize behaviour.
Exclude painting, automatic gap filling, edge scrolling, redo, persistent history and changes to the sample data.

## Decisions

### Select first and last slots

Use taps on empty space because a vertical drag already scrolls.
A first tap anchors one slot and another tap in the same free interval sets the opposite end, in either direction.
Include the whole tapped slot and show the exact start, exclusive end and duration before committing.
For example, tapping 10:30 and 10:45 selects 10:30–11:00.
Later taps adjust the second endpoint relative to the original anchor.
Keep selection in minutes through scrolling and zoom so a range can extend beyond the viewport.
Refuse a range crossing an allocation and retain the previous selection with a reason.
Tapping a card clears the selection and opens its existing editor.
Cancel or Back clears the draft.
A palette drag clears the selection and follows the existing single-slot drop path.

Offer Fill gap only for a free interval bounded by two entries.
Find the previous end and next start using the full day, including neighbours off screen.
Show both times before a project tap can save the interval.
Keep open-ended morning and evening space available through ordinary selection.

### Edit the handover explicitly

After holding and releasing a card, show a labelled shared handle at the centre of each touching edge, separate from the outer resize handles.
Reusing an ordinary resize handle would remove the option to leave a break.
Use the existing snap calculation and show both candidate intervals during the drag.
Keep the pair of original IDs and the fixed outer endpoints.
At release replace both entries in a candidate list, validate the entire sorted list once, then publish it once.
Sequential saves could reject a valid move as an overlap or leave a partial change.
Cancel on interruption, release outside the lane or stale neighbours.

### Undo one complete edit

Route creation, movement, resizing, paired edits, detail saves and confirmed deletion through a single commit operation in TimelineDay.
Keep one previous immutable entry list for the sample session.
Compare before publishing so unchanged saves, failed validation, selections and cancellation leave undo available.
Undo clears transient controls, restores the snapshot and consumes it without changing scroll, zoom or palette placement.
Expose a labelled action outside the scrolling lane and disable it while a gesture or modal editor owns input.

### Compare palette positions

Start on the right and offer a session-only Right/Bottom switch.
Reuse the six named controls with stable ordering, colour and accessible project names.
In the bottom layout use horizontal scrolling for overflow and upward movement into the lane for dragging.
Use the existing vertical scrolling and leftward drag on the right.
Measure the grid viewport independently of the palette and header for pinch and slider anchoring.
Replace assumptions that the lane extends to the bottom of the screen or that every palette touch is to its right.
Keep the initial 09:00 meeting visible on the reference emulator by fitting actions into the existing header.

## Risks / Trade-offs

- A short card can crowd the handles, so separate their touch areas and test single-slot entries at 50%.
- A range can include time outside the viewport, so keep its full interval visible and revalidate on project tap.
- Bottom placement trades visible hours for reach, so compare both positions at the same zoom before recommending a default.

## Phone comparison

Start each trial in a fresh session at the same zoom with the 10:00–12:30 period visible.
Delete only the Beta development entry from 10:30 to 12:15 to create a bounded gap.
Rebuild Alpha 10:30–11:00 and Beta 11:00–12:15 by dragging and resizing, then repeat from the same setup using first and last slot taps followed by a project tap.
For Beta tap 11:00 and 12:00 so the last selected quarter-hour ends at 12:15.
Fill gap would also book the break before Domestic, so test it separately.
In each run, move the handover to 11:15 and undo once.
Check that Admin still ends at 10:30 and the 10:00 and 12:15 breaks remain empty.
For a separate Fill gap trial, start fresh, shorten Beta to end at 11:00 and explicitly assign 11:00–12:30 to Gamma.
Undo that assignment and check the whole selected gap is empty again.
Repeat both methods with each palette position on the Pixel.
Record completion time, mis-taps, unwanted edits and which combination was easiest with one hand.
