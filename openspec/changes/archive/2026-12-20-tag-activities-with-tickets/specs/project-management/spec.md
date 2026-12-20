## MODIFIED Requirements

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
