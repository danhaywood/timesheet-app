# Review monthly totals by client and project

## Why

At month end the user needs to see how much time each client received and which projects contributed to that total.
The same report for the current month helps check progress before month end.

## What Changes

- Add an optional **Client** field to the [project editor](../archive/2026-12-20-manage-projects/proposal.md).
  Suggest existing client names and allow entering a new name or clearing the field.
- Open **Totals** from the working timeline in airplane mode.
  Default to the previous calendar month and provide a one-tap switch to the current month.
  Show the month and year independently of the date being edited.
- Default to **By client**, showing each client’s subtotal followed by the contributing projects and their durations.
  Omit projects without a client from this view and its total.
- Offer **By project** for every project with recorded time, including inactive projects and those without a client.
  Domestic follows the same rules as every other project.
  Leaving its Client blank keeps it out of client reports.
- Use the current project information for earlier work, so assigning a client today also groups last month’s time.
  Count each committed interval once and ignore gaps.
- Return to the same day, scroll position, zoom, palette placement and Undo state after reviewing totals.

## Capabilities

### New Capabilities

- `monthly-totals` defines month selection, project durations and client breakdowns from saved allocations.

### Modified Capabilities

- `project-management` adds an optional client to each project and defines its effect on previous months.

## Impact

Android’s `:app` needs a project editor field, a Room migration, a monthly query and a read-only report.
Existing projects start with no client and all saved allocations retain their project IDs.
The [roadmap](../../planned-changes/README.md) keeps web editing, export and sync separate.
This change excludes billing rates, invoices, a separate client directory and per-activity client overrides.

## Demonstration

On 20 December 2026, open Totals while editing any date.
The default period is November 2026.
For November, record Alpha for 3h and Beta for 1h 30m under Acme, Gamma for 2h under Northwind and Domestic for 45m with no client.

| November report | Expected result |
| --- | --- |
| By client | Acme 4h 30m (Alpha 3h, Beta 1h 30m) and Northwind 2h (Gamma 2h) |
| Client total | 6h 30m |
| By project | Alpha, Beta, Gamma and Domestic, totalling 7h 15m |

Switch to December and check that a 30m Alpha entry appears only in December.
Return to November, then close Totals and verify the original timeline date is unchanged.
