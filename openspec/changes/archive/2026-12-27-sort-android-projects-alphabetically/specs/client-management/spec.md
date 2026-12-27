## MODIFIED Requirements

### Requirement: Browse and create projects for a saved client

Client details SHALL list only the saved client’s active projects by code in the working palette’s favourites-first alphabetical order and offer Add project even when none are active.
A new client SHALL be saved before project or ticket actions become available.
Project creation from client details SHALL preselect the saved client, retain permanent ownership and return to the same client on save or cancellation.
Nested actions SHALL preserve unsaved parent fields and independently committed work.

#### Scenario: Inspect a client
- **WHEN** DSP has active TDA1 and inactive TDA2 and HAL has an active project
- **THEN** DSP details show only TDA1 while the directory still counts both DSP projects and removal remains blocked

#### Scenario: Create from an empty list
- **WHEN** the user chooses Add project on a saved client with no active projects and saves a unique code with the default colour
- **THEN** the new project appears once under that client and in the palette without requiring a separate name
- **AND** cancelling an outstanding client rename leaves the committed project intact

#### Scenario: Cancel a nested draft
- **WHEN** the user edits a client, starts a project, rotates the device and backs out of project creation
- **THEN** the client page retains its draft and no new project or pending operation appears

#### Scenario: Inspect favourite projects for one client
- **WHEN** TDA2 and CAUSEWAY are starred and Dan opens DSP with active TDA1 and TDA2
- **THEN** DSP lists TDA2 followed by TDA1 and excludes HAL’s CAUSEWAY
