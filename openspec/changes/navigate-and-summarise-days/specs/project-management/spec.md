## ADDED Requirements

### Requirement: Assign an optional client to a project

The Android project editor SHALL allow the user to set, change or clear one optional Client value offline.
The editor SHALL suggest existing client names, allow new names and treat blank input as no client.
Client names SHALL match regardless of case, surrounding whitespace or repeated internal whitespace.
The current assignment SHALL apply to the project’s recorded time across all months and the editor SHALL explain this before saving.
A successful save SHALL persist the client with the project, preserving its UUID, aliases and allocation links.
Cancelling or rolling back a save SHALL leave the previous assignment intact.

#### Scenario: Reuse a client
- **WHEN** Alpha is assigned to North Star and the user enters “ north  STAR ” on Beta
- **THEN** both projects share the same client heading North Star after save and offline restart

#### Scenario: Classify earlier work
- **WHEN** the user assigns a previously unassigned project to Acme after recording time last month
- **THEN** the previous month’s Acme subtotal includes that project’s time
- **AND** clearing Client removes it from the client breakdown while preserving its project total

#### Scenario: Change one assignment
- **WHEN** Alpha and Beta belong to Acme and Alpha is reassigned to Northwind
- **THEN** Alpha’s time moves to Northwind in both months and Beta’s time remains under Acme
- **AND** the allocations and project durations remain unchanged

#### Scenario: Upgrade existing data
- **WHEN** an installation with projects and saved allocations upgrades to support clients
- **THEN** all existing projects have no client and their earlier time remains available by project
- **AND** new projects can also be saved with Client blank
