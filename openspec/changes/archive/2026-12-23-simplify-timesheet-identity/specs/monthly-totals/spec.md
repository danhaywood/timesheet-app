## MODIFIED Requirements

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
