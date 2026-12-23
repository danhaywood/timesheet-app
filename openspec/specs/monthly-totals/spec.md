# Monthly totals

## Purpose

Review saved time offline for the previous or current calendar month by client and project.
## Requirements

### Requirement: Choose the reporting month offline

Opening Totals from the working timeline SHALL default to the previous local calendar month and the By client view.
The report SHALL show the month and year and allow switching between the previous and current calendar months independently of the timeline date.
Reviewing totals SHALL leave the selected day, visible time, zoom, palette placement, allocations and both Undo and Redo histories unchanged.

#### Scenario: Cross the year boundary
- **WHEN** the local date is 10 January 2027 and the user opens Totals while editing 15 October 2026
- **THEN** the report opens on December 2026 and Current month selects January 2027
- **AND** closing the report returns to 15 October 2026 without consuming Undo or Redo

#### Scenario: Keep the selected view
- **WHEN** the user switches to By project, selects Current month and recreates the activity
- **THEN** the same month and project view remain selected
- **AND** closing and reopening Totals starts again in By client for the previous calendar month

### Requirement: Calculate monthly project durations

By project SHALL show one row per project code with recorded time in the selected month and the sum of all rows.
Each committed allocation SHALL contribute its exclusive end minute minus start minute exactly once to its recorded local month.
The calculation SHALL exclude gaps, drafts, previews and failed writes.
The report SHALL include active and inactive projects with their current names and indicate inactive status in text.

#### Scenario: Count time across days and exclude breaks
- **WHEN** Alpha has entries at 09:00–10:00 and 10:15–11:00 on one day and 30m on another day of the same month
- **THEN** its single row shows 2h 15m even after the project is renamed and deactivated

#### Scenario: Include the final leap day slot
- **WHEN** one entry occupies 23:45–24:00 on 29 February 2028 and another occupies 05:00–05:30 on 1 March
- **THEN** February includes the first 15m and March includes only the second 30m

### Requirement: Break down each client’s total by project

By client SHALL group eligible projects by client code under the current client name, showing every contributing project’s duration, each client’s subtotal and the combined client total.
Projects awaiting assignment and projects of clients excluded from client totals SHALL be excluded from that view and its total.
Domestic SHALL follow the same assignment rule as every other project.
Both views SHALL provide accessible names and durations independent of colour.

#### Scenario: Reconcile the two views
- **WHEN** Acme has Alpha 3h and Beta 1h 30m, Northwind has Gamma 2h and Domestic has 45m under excluded Home
- **THEN** Acme shows both projects and 4h 30m, Northwind shows Gamma and 2h, and the client total is 6h 30m
- **AND** By project includes all four projects and totals 7h 15m

#### Scenario: Apply ordinary project rules to Domestic
- **WHEN** Domestic has 45m assigned to an included client and Admin has 15m with no client
- **THEN** the client breakdown includes Domestic and excludes Admin
- **AND** By project includes both

### Requirement: Keep monthly reports consistent with saved work

Reports SHALL reflect committed allocation edits, Undo, Redo, project changes and client changes and ignore obsolete query results.
The report SHALL distinguish loading, failed reads, a month with no time and a month containing only unassigned or excluded time.

#### Scenario: Retry a report read
- **WHEN** the user switches months before the first query completes and the second query fails
- **THEN** the report offers Retry without displaying stale rows or a misleading zero
- **AND** retry loads only the selected month

#### Scenario: Explain an empty client breakdown
- **WHEN** only projects without clients have recorded time in a month
- **THEN** By client explains the omission and offers By project to review the recorded time
- **AND** a month without any allocations instead shows zero recorded time and no rows

#### Scenario: Reflect an edit and Undo
- **WHEN** a 30m entry moves from an Acme project to a Northwind project
- **THEN** the next report transfers 30m between the clients without changing the overall recorded duration
- **AND** successful Undo restores both original subtotals
- **AND** closing Totals and successfully redoing the change transfers the same 30m exactly once in both project and client reports

#### Scenario: Explain a month with excluded time
- **WHEN** the only recorded time is Domestic under Home with inclusion disabled
- **THEN** By client explains the exclusion and offers By project to review the time

#### Scenario: Recalculate both months after a preference change
- **WHEN** each month has TDA1 for 1h and TDA2 for 45m under DSP and Domestic for 30m under Home and the user excludes Home
- **THEN** both client reports show DSP with both projects and a total of 1h 45m
- **AND** By project still totals 2h 15m in each month
- **AND** including Home restores the 30m under Home in both reports
