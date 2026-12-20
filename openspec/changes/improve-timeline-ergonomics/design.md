## Context

[Activity 9](proposal.md) builds on the existing TimeAxis, TimelineDay, WorkingTimeline and RoomDayStore.
The current header uses separate rows, the editor keeps project and description locally, and TimelineDay retains one previous list.
At the default font scale a 40 dp quarter-hour becomes about 10 dp at 25%.
A full-size line of text cannot fit inside every such interval.

## Goals / Non-Goals

Keep the Pixel grid useful with one hand, make time corrections precise and preserve a reliable way to reverse several edits.
Keep both palette positions, shared-boundary dragging and offline operation.
Exclude Redo, durable history, cross-day edits, new palette positions and changes to reporting rules.
Evaluate edge scrolling and handle reach in the Pixel trial before changing gesture thresholds.

## Decisions

### Measure the header and share one zoom model

Lay out Previous, a compact date button, Next, minus, a flexible slider and plus on one row at standard Pixel portrait size.
Use the existing action area for Today and a percentage button that resets to 100%.
Keep the full date in the date button’s accessible name and show it in the picker.
If text or available width leaves less than 96 dp for the slider after providing 48 dp button targets, wrap the zoom group together.
Keep sample dates fixed and preserve the existing 100% slot height.
Use the same Zoom bounds for all inputs and stops at 25%, 50%, 75%, 100%, 125% and 150% for buttons.
Keep fractional anchors through a gesture and clamp scrolling when the whole day fits.

### Keep time geometry accurate

Continue using TimeAxis for drawing and hit testing.
Increasing each short card to a minimum height would visually occupy neighbouring time.
When text cannot fit, draw a distinct outlined interval and offer its full label through a time-ordered chooser and semantics.
For compressed slots, resolve a tap within a 48 dp vertical area into individually labelled entries and free quarter-hours.
Open the editor directly for an unambiguous entry and preserve direct slot selection when unambiguous.
Keep scrolling, long press and palette drops independent of the chooser.
Allow a user to select an entry for editing without needing to drag its handles.
Space hour labels to avoid overlap while retaining the tick marks.

### Give project names more room

Use more of the available dialog width while leaving a small margin inside the screen insets.
Keep two project chips side by side when both labels fit with their colour markers, padding and selection state.
Give longer chips a full row when needed, preserving catalogue order, text size and touch targets.
At enlarged text sizes allow wrapping only when a full row cannot accommodate the label.

### Edit integer quarter-hours

Capture the original entry and nearest neighbours once when opening the editor.
Use the previous end or original start minus 120 minutes for the lower bound and the next start or original end plus 120 minutes for the upper bound.
Clamp to 300 and 1440 minutes respectively.
Convert Material 3 RangeSlider positions to integer slot indices and constrain only the moving endpoint.
For a span of N slots use N − 1 interior stops and keep the handles at least one slot apart.
With one slot show fixed times.
Offer labelled earlier and later buttons per endpoint with disabled limits and announce the selected times and duration.
Keep the summary visible while scrolling through projects and notes.
Use a single draft keyed by date and allocation UUID through recreation.
Validate the original and the proposed interval against current data before saving.
On conflicting edits explain the conflict and allow reopening against the refreshed day.
Delete targets the original saved record, independent of draft values.

### Record history at commit

Replace TimelineDay’s previous list with a stack of ordered day snapshots.
The working window has at most 76 non-overlapping allocations and unchanged immutable entries can be shared between snapshots.
Keep all successful steps for the displayed day in memory.
Append the prior list once on publication of a changed edit and pop once on publication of a successful restore.
Undo does not create an inverse step.
A new edit after Undo appends to the remaining history.
Use WorkingTimeline’s existing pending write and read-back reconciliation to distinguish rollback from lost acknowledgement.
Keep the editor open through pending Save or Delete, offer Retry or Discard for a known failure and close on successful publication.
Use the same history rules synchronously for temporary samples.

Rebind every retained list by project UUID on catalogue refresh, including inactive projects.
A real change of date or process restart starts a new stack.
If external changes replace the saved allocations, invalidate incompatible snapshots and tell the user that the day was refreshed.
Replaying an old full day over newer work would lose data.

## Risks / Trade-offs

- A chooser adds a tap on dense days.
  Check adjacent short entries, a free slot and both palette positions on the Pixel.
- Immediate deletion increases the cost of an accidental tap.
  Separate Delete from Save, announce success and keep Undo visible until history expires.
- Closely spaced thumbs can be hard to distinguish on a long range.
  Verify independent buttons with TalkBack, large text and the keyboard open.

## Migration Plan

Use the existing database and transaction boundary.
Update the Android verification guide and test expectations for the zoom stops, compact labels and one-tap deletion.
No records require conversion and reverting the UI leaves saved edits readable.
