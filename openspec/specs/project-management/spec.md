# Project management

## Purpose

Manage the project palette offline and find projects by familiar names while preserving earlier work.
## Requirements
### Requirement: Manage projects offline
The working timeline SHALL provide access to a flat list of active and inactive projects in airplane mode.
The user SHALL be able to create a project and edit its name, colour and aliases together.
The form SHALL indicate the selected colour independently of colour perception and support cancellation without changes.

#### Scenario: Create a project
- **WHEN** the user saves Borealis with a labelled green swatch and the aliases North and Aurora
- **THEN** Borealis appears once at the end of the active list with the selected colour and both aliases
- **AND** existing projects retain their relative positions

#### Scenario: Cancel a correction
- **WHEN** the user changes Alpha’s name and colour, adds an alias and cancels
- **THEN** the list, search results and saved entries remain unchanged

### Requirement: Find a project by a familiar name
The manager SHALL ignore case and surrounding or repeated whitespace when comparing names and aliases.
The form SHALL reject blank or duplicate project names across both lists and blank aliases, repeated aliases or aliases equal to the same project’s name.
Search SHALL match portions of names and aliases, list each match once with its display name and status and require the user to select the intended project.
The manager SHALL allow different projects to share aliases.

#### Scenario: Reject a duplicate
- **WHEN** an inactive project is named North Star and the user submits “ north  STAR ” as a new project
- **THEN** the form explains the conflict and preserves the draft for correction

#### Scenario: Resolve a shared nickname
- **WHEN** active Borealis has aliases North and Northern and inactive Atlas has alias North and the user searches for NORTH
- **THEN** both names appear once with their statuses and neither is automatically chosen

### Requirement: Retire and restore a project
The user SHALL be able to deactivate and reactivate any project while retaining its identity, aliases and palette position.
The manager SHALL remain reachable when there are no active projects.

#### Scenario: Restore the last project
- **WHEN** the user deactivates the last active project
- **THEN** the empty palette offers a route to create or reactivate a project
- **AND** reactivating Domestic makes it available for a chore while a coffee break can remain empty

#### Scenario: Restore the original order
- **WHEN** the user deactivates Beta, creates Borealis and reactivates Beta
- **THEN** Beta returns between Alpha and Gamma and Borealis stays last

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
