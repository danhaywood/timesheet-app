## Context

[Activity 6](../archive/2026-12-20-persist-timesheet-locally/design.md) stores local dates and wall-clock minutes, with an index on date and start.
[Activity 7](../archive/2026-12-20-manage-projects/design.md) gives each project a stable UUID and retains inactive projects in the catalogue.
The [monthly report](proposal.md) needs intervals across many days while the editor observes one day at a time.

## Goals / Non-Goals

Make the previous calendar month immediately useful for client reporting and the current month easy to check.
Retain an independent project view for reconciling all recorded time.
Keep the existing day navigation, editing and save recovery behaviour.
Exclude separate client administration, historical client assignments, a Work classification and daily or weekly reports.

## Decisions

### Keep one optional client name on the project

Add a nullable client name to Project and ProjectRow.
Use a text field with suggestions from distinct existing client names across active and inactive projects.
Reuse the project name helpers to trim and collapse whitespace and compare case-insensitively using Locale.ROOT.
Treat blank input as null and reuse an existing spelling for matching names.
Keep project name uniqueness and aliases unchanged.
Include the field in project validation, stale checks, retries and the existing project save transaction.

A single field lets the user classify existing work without editing individual allocations or maintaining a separate client directory.
Apply the current assignment to every month and explain that effect in the form.
Changing or clearing a client affects only that project’s grouping, including earlier months.
If a project moves between clients and earlier reports must keep their old grouping, create a separate project for the new work.

### Select months independently of day navigation

Open a read-only Compose report from a labelled Totals action in the idle working timeline.
Keep the timeline mounted underneath and use the existing guards for edits and unresolved writes.
Keep the debug sample separate.
On opening, use the device’s current local YearMonth minus one month, even when the timeline shows an older day.
Provide Previous month and Current month controls, a full month and year heading, and By client and By project views.
Keep the chosen month and view through recreation and preserve the view when switching months.
Keep the displayed period explicit if the calendar rolls over while reviewing it.
Resolve the two shortcuts against the current local month when invoked.
Reopen on the previous month in By client.

### Derive both views from the same project rows

Query committed allocations with dates from the first local date of the selected month inclusive to the first date of the next month exclusive.
Include all saved dates in that calendar month.
Join projects by UUID, including inactive projects, and sum end minute minus start minute per project using integer minutes.
An allocation ending at 24:00 belongs entirely to its recorded date.
Use a single observable Room query referencing both tables, avoiding a query per day or a stored totals cache.
Switch subscriptions with the selected month, reject results for obsolete periods and distinguish loading, error with retry and an empty result.

By project shows all returned rows in catalogue order and their combined recorded duration.
By client groups only rows with a client by normalised name, sorts clients by name and keeps catalogue order within each group.
Each client subtotal is the sum of its project rows and the client total sums those subtotals.
Label the two totals distinctly and explain that By client omits projects without a client.
When time exists only on unassigned projects, offer By project and explain where to set Client.
Use scrollable rows, wrapping names, readable durations such as 1h 45m and accessible labels for project, client, duration and inactive status.

## Risks / Trade-offs

- Spelling differences can split a client’s total.
  Suggest existing names and test case and whitespace variants.
- The initial client view may be empty after upgrading.
  Distinguish missing assignments from a month with no time and keep project totals immediately accessible.
- Current assignments can revise an earlier report.
  Make the effect visible before saving and test reassignment across both periods.

## Migration Plan

Export Room schema 3 and add a nullable client column to projects in the version 2 to 3 migration.
Keep the version 1 to 2 path and existing database exclusions.
Leave every existing and newly seeded project unassigned, including Domestic.
Verify direct and chained upgrades on populated test databases without rewriting allocations or aliases.
Keep the database intact on failure and support retry without destructive fallback.
