## MODIFIED Requirements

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

## REMOVED Requirements

### Requirement: Assign an optional client to a project

**Reason**: Every project save now requires a shared client record.
**Migration**: Convert nonblank labels into links and list unresolved legacy projects for assignment.

## ADDED Requirements

### Requirement: Select one client for every project save

The offline editor and store SHALL require exactly one existing client on create and edit, including inactive projects.
The editor SHALL display the current selection, search client names by normalised substring and support adding a client without losing the draft.
The editor SHALL explain that a reassignment affects all months before saving.
Saving SHALL preserve project identity and allocation links and commit the client with the other project fields.
Cancelling or failing a project save SHALL preserve the previous assignment.

#### Scenario: Require explicit selection
- **WHEN** the user enters TDA1 and types part of DSP without selecting a result
- **THEN** saving is blocked with guidance to choose or add a client
- **AND** selecting DSP allows TDA1 to be saved and reopened offline with DSP selected

#### Scenario: Add the first client inline
- **WHEN** the user enters a project name, colour and aliases, then adds and saves ECP in the picker
- **THEN** the draft retains those fields and selects ECP
- **AND** cancelling the project leaves ECP available with no project created

#### Scenario: Change one assignment
- **WHEN** the user moves TDA1 from DSP to HAL while TDA2 remains with DSP
- **THEN** only TDA1 moves in both months and all project durations remain unchanged
- **AND** a later failed reassignment leaves TDA1 with HAL

### Requirement: Resolve missing legacy assignments

Projects SHALL list all unresolved projects, allow assignment in stages and retain their active or inactive status.
Existing active projects SHALL remain usable on the timeline during setup.

#### Scenario: Resume after interruption
- **WHEN** the user assigns Home to Domestic and restarts while inactive Admin remains unresolved
- **THEN** only Admin remains in Needs client and its earlier time is available By project
- **AND** assigning Admin to HAL removes it from that list without reactivating it
