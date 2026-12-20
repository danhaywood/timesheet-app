# Review daily and per-project totals

## Why

The [working timeline](../archive/2026-12-20-persist-timesheet-locally/proposal.md) shows when each activity happened, but checking a day still means adding up separate intervals by hand.
A daily total and a project breakdown help the user spot missing work or time assigned to the wrong project before leaving the day.

## What Changes

- Show a compact recorded duration for the selected day on the working timeline.
  Tap it to open a read-only breakdown with the full date and one row per project with recorded time.
- Count each saved interval once, including short entries and the final quarter-hour ending at 24:00.
  Leave gaps out of the calculation.
- Include Domestic in **Recorded** and exclude it from **Work**.
  Show both figures in the breakdown and identify the excluded project.
- Group entries by [project identity](../archive/2026-12-20-manage-projects/design.md) and show current names and colours, including projects that have since become inactive.
- Update the figures after successful edits, Undo and date changes.
  Keep drafts, previews and failed saves out of the totals.
- Make an empty day distinguishable from loading and read failure.
  Preserve the selected date, zoom, scroll position, palette placement and Undo when reviewing the breakdown.

## Capabilities

### New Capabilities

- `daily-totals` defines offline duration calculations, project grouping and the read-only summary for the selected working day.

### Modified Capabilities

The existing timeline, project and storage requirements remain in force.

## Impact

This change affects Android’s `:app` module and its unit and Compose tests.
Use the existing selected day and project catalogue without a new database table, network request or backend change.
Weekly reports, billing, ticket breakdowns, export, sync and the [later timeline refinements](../../planned-changes/improve-timeline-ergonomics/proposal.md) remain separate.

## Demonstration

In airplane mode, record Alpha from 09:00 to 10:00 and Beta from 10:15 to 11:00.
The breakdown shows 1h 45m recorded and worked, with 1h for Alpha and 45m for Beta.
Add Domestic from 11:00 to 11:30 and check that Recorded rises to 2h 15m while Work stays at 1h 45m.
Reassign Beta’s entry to Alpha and verify that Alpha now accounts for all 1h 45m of work.
Undo the reassignment, visit an empty date and return to verify the original three rows.
