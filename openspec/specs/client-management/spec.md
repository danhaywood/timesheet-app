# Client management

## Purpose

Maintain clients offline and control which clients contribute to monthly client totals.
## Requirements
### Requirement: Maintain clients offline

The user SHALL be able to open Clients from Projects, create a client before creating any projects and rename a client offline.
The list SHALL display clients alphabetically with project counts including inactive projects.
Names SHALL be nonblank and unique after trimming, collapsing whitespace and ignoring case.
New or changed names SHALL be limited to 100 UTF-16 units after whitespace cleaning.
The editor SHALL display name validation beside the client name and removal restrictions beside the removal action.
Creation SHALL require a unique immutable client code and a rename SHALL retain that code and update linked projects and reports across all months.
The store SHALL trim and collapse whitespace, uppercase independently of locale and reject blank, reserved or over-100-unit UTF-16 codes.
A failed save SHALL retain the draft for correction and cancellation SHALL discard unsaved edits.

#### Scenario: Create and rename a client
- **WHEN** the user opens the starter catalogue in airplane mode and renames DSP to DSP Consulting
- **THEN** the list shows DSP Consulting once with two projects after restart
- **AND** both projects refer to the original code DSP

#### Scenario: Protect an existing code
- **WHEN** the user tries to replace DSP or create another client with code " dsp "
- **THEN** the editor prevents saving and the store rejects a direct equivalent write

#### Scenario: Reject invalid names
- **WHEN** DSP Consulting exists and the user tries to rename HAL to “ dsp  CONSULTING ” or a blank name
- **THEN** the editor explains the problem and retains the draft
- **AND** cancelling leaves HAL and DSP Consulting unchanged

### Requirement: Protect client references

The app SHALL allow removal of unused clients and prevent deletion while any project or retained ticket references the client.

#### Scenario: Retain a client with only inactive projects
- **WHEN** Domestic is inactive and still assigned to Home
- **THEN** Clients explains why Home cannot be removed
- **AND** the explanation does not suggest reassignment or deactivation as a way to remove Home

#### Scenario: Handle concurrent assignment
- **WHEN** a project links to a previously unused client before a pending deletion commits
- **THEN** the deletion fails and both records remain linked

#### Scenario: Retain a ticket catalogue
- **WHEN** a legacy client has no projects and retains an unlinked ticket
- **THEN** the client list explains why deletion is blocked and preserves the ticket number and client code

#### Scenario: Remove an unused client
- **WHEN** an inline client was created but its project was cancelled and no tickets reference the client
- **THEN** the user can still remove that client

### Requirement: Choose whether a client contributes to client totals

The client editor SHALL offer Include in client totals, enabled by default for new and migrated clients except the preconfigured Home client.
Saving this choice SHALL affect all months without changing project totals.

#### Scenario: Persist an exclusion independently of the name
- **WHEN** the user disables inclusion for Home, renames it Household and restarts offline
- **THEN** Household still has inclusion disabled and a newly created client defaults to included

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
