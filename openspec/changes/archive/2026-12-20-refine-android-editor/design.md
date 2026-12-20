## Context

[Activity 11](proposal.md) follows the Pixel trial of multi-step Undo and the wider allocation editor.
DailyTimeline currently switches between a vertical column and a horizontal row.
TimelineGestures uses that switch to decide which gesture scrolls the palette.
AllocationEditor measures and lays out every project chip even when the user only wants to edit a note.
TimelineDay holds prior allocation lists and WorkingTimeline carries a Boolean identifying Undo through a pending save.

## Goals / Non-Goals

Keep the right-hand palette easy to scan, recover a sequence of undone edits and keep the size of a closed project field independent of the project count.
Preserve the existing daily grid, sample isolation, catalogue rules, offline transactions and reporting rules.
Exclude durable or cross-day history, Undo of catalogue edits, ticket entry, sync and backend work.

## Decisions

### Give each project a full-colour cell

Remove the saved position, bottom scroll state, switch and horizontal layout branch from normal and sample timelines.
Keep the right column within its existing width budget so the grid and its time labels retain their space.
Start with 56 dp minimum height, a 2 dp gap and an opaque project-colour fill across the cell.
The existing 48 dp row contains only a 10 dp swatch, so increasing padding alone would leave the same visual problem.
Choose black or white text for the higher contrast against the rendered fill.
Use an outline for press or drag feedback and expose the full name and available action to accessibility services.
Allow a second line for similar project names.
Use the visible cell bounds for hit testing and keep vertical scrolling distinct from a leftward drag towards the grid.
Keep the existing project management route even with no active projects.

### Cancel a pending selection

Clear the anchor and highlight if a resolved slot tap would reproduce the same selected interval.
Apply this after resolving dense choices so other taps can still shorten or extend a range.
Keep Cancel and Back and never submit an edit for cancellation.

### Move between committed snapshots

Replace the Undo Boolean with an explicit edit kind for a new edit, Undo or Redo.
Keep two ordered stacks of immutable allocation snapshots on TimelineDay.
The top is the most recent item in each stack.
A snapshot captures the entire ordered day, so a shared boundary or combined editor save stays one operation.
Replaying gestures would risk generating a new ID or applying different time limits.

| Verified operation | Next displayed day | Undo stack | Redo stack |
| --- | --- | --- | --- |
| Changed edit | Validated draft result | Push previous day | Clear |
| Undo | Top of Undo | Pop | Push previous day |
| Redo | Top of Redo | Push previous day | Pop |

Read the target without popping and carry the operation kind through submission, Retry and reconciliation.
Only publish the transition once the write succeeds or a read confirms the intended result.
Use the same transition immediately in the isolated samples.
Keep normal edits on the existing save path.
Use the guarded restore path only for retained history targets, including committed assignments to now inactive projects.
On a verified rollback keep both stacks intact and allow Retry or Discard.
After a failed verification read, retry the read before considering another write.
If a different day revision replaces the expected entries, invalidate incompatible history and show the refreshed day.
Rebind projects by UUID across both stacks on catalogue-only changes.
A date change or process restart clears both stacks while a configuration change retains them.
The saved day remains the sole input to monthly reports.

### Put both history actions within reach

Replace the palette switch and Undo text button with adjacent standard Undo and Redo icons in the header.
Use labelled Material 3 icon buttons with the existing header wrapping rules.
Keep disabled icons in place when their stack is empty.
Block both while a gesture, editor or pending submission owns the interaction.
Announce successful changes, including a redone deletion, after publication.

### Keep one project field in the editor

Use a read-only, full-width exposed drop-down bound to the draft project UUID.
A scrollable, height-limited popup keeps the notes and slider in place as the catalogue grows.
Show the current project and colour, mark the chosen option with a check and provide a spoken selected state.
Offer active projects in catalogue order and allow the original inactive assignment to be retained or restored within its own draft.
If no replacement is available, keep the inactive name visible and time and note editing available.
Dismiss the keyboard when opening the list and return focus to the field on dismissal.
Back closes the popup before it can cancel the editor.
Keep popup visibility transient and preserve the draft through recreation.
Allow wrapping at large text sizes and keep the editor body scrollable with its action row accessible.

## Risks / Trade-offs

- Taller cells expose fewer projects at once.
  Check the final project in the realistic sample and tune cell height and spacing during the Pixel trial.
- Similar colours can obscure state.
  Check contrasting labels, outlines and spoken actions in both themes.
- A stale write could overwrite newer work.
  Exercise stale snapshots, repeated taps and lost acknowledgements against the existing storage checks.
- Previous device tests depend on the Palette switch, Undo text and chip tags.
  Migrate those checks to the new controls while retaining their timeline and editor assertions.

## Migration Plan

No database or API migration is required.
Existing saved entries and project colours remain valid.
Rolling back the UI leaves the last committed day readable and discards session history on restart.
