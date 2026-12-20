# Project management

## Purpose

Manage the project palette offline and find projects by familiar names while preserving earlier work.
## Requirements
### Requirement: Manage projects offline
The working timeline SHALL provide access to a flat list of active and inactive projects in airplane mode.
The user SHALL be able to create a project and edit its client, name, colour and aliases together.
The form SHALL indicate the selected colour independently of colour perception and support cancellation without changes.

#### Scenario: Create a project
- **WHEN** the user saves Borealis for HAL with a labelled green swatch and the aliases North and Aurora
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

### Requirement: Select one client for every project save

The offline editor and store SHALL require exactly one existing client on create and edit, including inactive projects.
The editor SHALL display the current selection, search client names by normalised substring and support adding a client without losing the draft.
The editor SHALL explain that a reassignment affects all months before saving.
A client change SHALL be blocked with an explanation if any saved activity for the project on any date has ticket links or if current Undo or Redo could restore incompatible links.
The store SHALL recheck saved links atomically before changing the client.
Saving SHALL preserve project identity and allocation links and commit the client with the other project fields.
Cancelling or failing a project save SHALL preserve the previous assignment.

#### Scenario: Require explicit selection
- **WHEN** the user enters TDA3 and types part of DSP without selecting a result
- **THEN** saving is blocked with guidance to choose or add a client
- **AND** selecting DSP allows TDA3 to be saved and reopened offline with DSP selected

#### Scenario: Add a client inline
- **WHEN** the user enters a project name, colour and aliases, then adds and saves Acme in the picker
- **THEN** the draft retains those fields and selects Acme
- **AND** cancelling the project leaves Acme available with no project created

#### Scenario: Change one assignment
- **WHEN** the user moves TDA1 from DSP to HAL while TDA2 remains with DSP and TDA1 has no ticket dependencies
- **THEN** only TDA1 moves in both months and all project durations remain unchanged
- **AND** a later failed reassignment leaves TDA1 with HAL

#### Scenario: Protect earlier tagged work
- **WHEN** yesterday’s TDA1 activity carries a DSP ticket and the user attempts to move TDA1 to ECP today
- **THEN** the app explains the dependency and leaves the entire project and its links unchanged
- **AND** ordinary name and colour changes within DSP remain possible

#### Scenario: Protect a pending history restoration
- **WHEN** the only tagged TDA1 entry is deleted and Undo could restore it
- **THEN** a change of TDA1’s client is blocked with an explanation of the session history
- **AND** after switching days with no saved links remaining, reassignment succeeds

### Requirement: Resolve missing legacy assignments

Projects SHALL list all unresolved projects, allow assignment in stages and retain their active or inactive status.
Retained active projects SHALL remain usable on the timeline during setup.

#### Scenario: Resume after interruption
- **WHEN** the user assigns Home to Chores and restarts while inactive Admin remains unresolved
- **THEN** only Admin remains in Needs client and its earlier time is available By project
- **AND** assigning Admin to HAL removes it from that list without reactivating it
