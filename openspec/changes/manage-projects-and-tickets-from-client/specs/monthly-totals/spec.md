## MODIFIED Requirements

### Requirement: Calculate monthly project durations

By project SHALL show one row per project code with recorded time in the selected month and the sum of all rows.
Each committed allocation SHALL contribute its exclusive end minute minus start minute exactly once to its recorded local month.
The calculation SHALL exclude gaps, drafts, previews and failed writes.
Both views SHALL label each included project by code in visible and accessible text and indicate inactive status in text.

#### Scenario: Count time across days and exclude breaks
- **WHEN** Alpha has entries at 09:00–10:00 and 10:15–11:00 on one day and 30m on another day of the same month
- **THEN** its single row shows 2h 15m even after the project is deactivated

#### Scenario: Include the final leap day slot
- **WHEN** one entry occupies 23:45–24:00 on 29 February 2028 and another occupies 05:00–05:30 on 1 March
- **THEN** February includes the first 15m and March includes only the second 30m
