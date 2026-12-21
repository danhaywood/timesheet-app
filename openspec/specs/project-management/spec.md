# Project management

## Purpose

Manage the project palette offline and find projects by familiar names while preserving earlier work.
## Requirements
### Requirement: Manage projects offline
The working timeline SHALL provide access to a flat list of active and inactive projects in airplane mode.
The user SHALL be able to choose a client when creating a project and edit its name, colour and aliases after creation.
The form SHALL display uppercase project names while typing or pasting and bring validation into view beside the name, client or affected alias.
The form SHALL indicate the selected colour independently of colour perception and support cancellation without changes.

#### Scenario: Create a project
- **WHEN** the user saves Borealis for HAL with a labelled green swatch and the aliases North and Aurora
- **THEN** BOREALIS appears once at the end of the active list with the selected colour and both aliases
- **AND** existing projects retain their relative positions

#### Scenario: Cancel a correction
- **WHEN** the user changes Alpha’s name and colour, adds an alias and cancels
- **THEN** the list, search results and saved entries remain unchanged

### Requirement: Find a project by a familiar name
The manager SHALL ignore case and surrounding or repeated whitespace when comparing names and aliases.
The form SHALL reject blank or duplicate project names across both lists and blank aliases, repeated aliases or aliases equal to the same project’s name.
Search SHALL match portions of names and aliases, list each match once with its display name and status and require the user to select the intended project.
The manager SHALL allow different projects to share aliases.

Project codes SHALL be stored and displayed in locale-independent uppercase and SHALL be globally unique after locale-independent uppercasing, whitespace cleaning and lowercasing.
The editor SHALL limit the cleaned uppercase code and each cleaned alias to 100 UTF-16 units, reject commas within an alias and limit the comma-space joined aliases to 1000 units.
Aliases SHALL be compared against the canonical code and each other ignoring case.

#### Scenario: Reject a duplicate
- **WHEN** an inactive project is named North Star and the user submits “ north  STAR ” as a new project
- **THEN** the form explains the conflict and preserves the draft for correction

#### Scenario: Resolve a shared nickname
- **WHEN** active Borealis has aliases North and Northern and inactive Atlas has alias North and the user searches for NORTH
- **THEN** both names appear once with their statuses and neither is automatically chosen

#### Scenario: Detect a server-side collision
- **WHEN** an inactive project named Straße exists and the user tries to save STRASSE under a different client
- **THEN** saving fails with a duplicate code explanation and the draft is retained

#### Scenario: Preserve alias spelling
- **WHEN** the user saves BA-CM (maint) with a valid mixed-case alias and later searches for MAINT
- **THEN** the project appears once as BA-CM (MAINT) with its mixed-case alias

#### Scenario: Validate aliases before save
- **WHEN** the user enters one alias containing a comma or a list whose formatted length exceeds 1000
- **THEN** the editor identifies the problem and leaves the stored aliases unchanged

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
For creation and an unresolved legacy project the editor SHALL allow explicit selection, normalised substring search and inline client creation without losing the draft.
The editor SHALL explain before saving that client selection is permanent.
Once assigned, the editor SHALL show the current client name read-only and explain how to use another project for future work.
The store SHALL reject clearing or replacing that UUID regardless of activity, ticket or session history.
Saving SHALL preserve existing project identity and allocation links.
Cancelling or failing a save SHALL preserve the previous assignment.

#### Scenario: Require explicit selection
- **WHEN** the user enters TDA3 and types part of DSP without selecting a result
- **THEN** saving is blocked with guidance to choose or add a client
- **AND** selecting DSP allows TDA3 to be saved and reopened offline with DSP selected

#### Scenario: Add a client inline
- **WHEN** the user enters a project name, colour and aliases, then adds and saves Acme in the picker
- **THEN** the draft retains those fields and selects Acme
- **AND** cancelling the project leaves Acme available with no project created

#### Scenario: Keep an unused project with its original client
- **WHEN** the user reopens a newly saved DSP project without bookings, deactivates it and restarts
- **THEN** DSP remains visible without a reassignment control in both states and ordinary edits remain available

#### Scenario: Complete a legacy assignment once
- **WHEN** the user assigns an inactive unassigned project to HAL and later renames HAL
- **THEN** the project remains inactive, shows the new client name read-only and retains its historical time

#### Scenario: Preserve activity editing
- **WHEN** the user moves one untagged activity from TDA1 to an active ECP project and invokes Undo
- **THEN** the entry returns to TDA1 and both projects retain their original clients

### Requirement: Resolve missing legacy assignments

Projects SHALL list all unresolved projects, allow assignment in stages and retain their active or inactive status.
Retained active projects SHALL remain usable on the timeline during setup.

#### Scenario: Resume after interruption
- **WHEN** the user assigns Home to Chores and restarts while inactive Admin remains unresolved
- **THEN** only Admin remains in Needs client and its earlier time is available By project
- **AND** assigning Admin to HAL removes it from that list without reactivating it
