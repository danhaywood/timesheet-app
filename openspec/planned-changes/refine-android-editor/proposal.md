# Simplify the Android palette and activity editor

[Roadmap](../README.md) · Outline proposal

## Why

The Pixel trial showed that the right-hand palette is sufficient and that listing every project in the editor leaves little space for notes and [optional tickets](../../changes/archive/2026-12-20-tag-activities-with-tickets/proposal.md).
Users also need a way to reverse an accidental Undo.

## Proposed scope

### Right-hand palette

Keep the scrollable palette on the right and remove the bottom layout and Palette button.
Retain project management, selection and drag-to-create.
Make each cell taller by using more of the space between entries.
Try the project colour as the cell background, with contrasting text and a selection indicator that works without colour.

### Undo and Redo

Use standard Undo and Redo icons with accessible labels and disable each when unavailable.
Redo should reapply the most recently undone edit, one step at a time, within the same day and session as Undo.
Clear the remaining Redo steps when a new edit commits after Undo.
Cancelling a draft or failing to save must leave both histories intact.

### Project selection

Replace the list of project chips in the activity editor with a drop-down showing the current project.
Keep the full ECP names readable in the field and menu on the Pixel, with a large-text fallback.
Preserve draft times and notes while choosing a project.
Leave space for the optional ticket picker planned in Activity 12.

## Pixel trial

Select and drag projects from the right-hand palette, checking contrast, spacing and scrolling with the full sample catalogue.
Change project and times together, delete the activity, undo twice and redo twice.
Undo again and save a different edit to check that Redo becomes unavailable.
Check the project menu, time controls and notes with the keyboard open and at enlarged text sizes.
