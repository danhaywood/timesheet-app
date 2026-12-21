# Double-tap a palette project to edit it

[Before 24c on the roadmap](../README.md) · Outline proposal

## Scope

Replace the Android project palette’s long-press edit gesture with a double tap on the same project.
Keep the accessible Edit action and existing single-tap assignment, scrolling and dragging behaviour.
Recognise the double tap before the first tap can assign time or queue an edit.
Leave gestures on timeline activities and the time axis unchanged.

## Demonstration

Select 09:00–10:00 and double-tap TDA2.
Verify the project editor opens and cancelling leaves bookings, Undo history and the pending count unchanged.
Check that holding TDA2 no longer opens its editor and a single tap assigns the selected range exactly once.
