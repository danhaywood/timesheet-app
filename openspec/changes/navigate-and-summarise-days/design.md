## Context

[Activity 6](../archive/2026-12-20-persist-timesheet-locally/design.md) already handles Previous, Next, Today and the date picker.
WorkingTimeline exposes the selected local date, storage status and a TimelineDay whose entries change after commit.
[Activity 7](../archive/2026-12-20-manage-projects/design.md) separates the full project catalogue from the active palette.
The [proposal](proposal.md) uses those existing sources for the summary.

## Goals / Non-Goals

Make it possible to check one day offline at a glance and inspect how its time is distributed across projects.
Keep the full timeline available for editing and avoid adding a permanent panel above the grid.
Exclude new navigation, editing from the summary, reports across dates and changes to the debug sample.

## Decisions

### Calculate once from the displayed day

Use a pure Kotlin calculation taking the selected date, committed entries and full ordered catalogue.
For each allocation add its exclusive end minute minus its start minute to its project UUID’s subtotal.
Use integer wall-clock minutes throughout, including 1440 for the end of the selected date.
There are at most 76 disjoint quarter-hour entries between 05:00 and 24:00.
Recomputing from these entries is cheap and avoids coordinating a second query or repairing cached totals after Undo.

Build rows by walking the catalogue in palette order, including inactive projects with recorded time.
Keep the current name, colour and active status alongside each duration.
Skip unused projects and sum the rows to obtain Recorded.
The original Domestic project is identified by its stable UUID, so a rename preserves its treatment and a different project called Domestic counts as work.
Subtract the original Domestic subtotal from Recorded to obtain Work.
Include Admin and new projects in Work.
Label the excluded row “Excluded from Work” so its treatment remains visible after a rename.

### Keep review within the timeline

Place a text button such as **Recorded 2h 15m** beside Projects in the existing idle status area.
Keep the device-only message visible and allow wrapping on narrow screens or with enlarged text.
Editing guidance and recovery actions take precedence while the user is interacting or storage is busy.
Present the breakdown as a scrollable Material 3 bottom sheet with the full selected date, Recorded, Work and the project rows.
Use a text label for inactive projects and provide spoken durations in hours and minutes.
Use compact durations such as 0m, 45m, 1h and 1h 45m.
A sheet avoids squeezing the grid when many projects have entries.
Back, dismissal or a labelled Close button returns to the same timeline without issuing a write.

### Keep dates and storage outcomes consistent

Read the current entries in Compose so that replacing entries within the same TimelineDay invalidates the result.
Derive the button and sheet from the same summary.
Only offer review for an available, committed day when the timeline is idle.
Treat Loading and ReadFailed as unavailable and prioritise Saving, Retry and Discard over any summary action.
Close the sheet if the selected day changes or becomes unavailable.
A refreshed snapshot of the same day updates the visible rows.
An empty, successfully loaded day has zero minutes and a clear empty state.

## Risks / Trade-offs

- A user may repurpose the original Domestic project.
  Make its exclusion explicit and revisit configurable work categories separately if needed.
- Long labels or a large font can obscure durations.
  Allow names to wrap and test a scrollable breakdown with both palette positions and TalkBack.
- Future [ticket tags](../../planned-changes/tag-activities-with-tickets/proposal.md) can associate several tickets with one allocation.
  Keep the calculation based on the allocation list so every interval contributes once.

## Migration Plan

The existing Room schema and snapshots contain all required inputs.
The change needs no data migration and can be reverted without affecting stored timesheets.
