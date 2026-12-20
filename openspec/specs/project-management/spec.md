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
