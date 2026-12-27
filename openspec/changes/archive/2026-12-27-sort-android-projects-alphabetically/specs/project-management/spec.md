## MODIFIED Requirements

### Requirement: Manage projects offline

The working timeline SHALL provide access to a flat list of active and inactive projects in airplane mode.
The user SHALL select a client and code at creation and be able to edit the colour and optional description.
The editor SHALL use the project code as its only project label and omit the project name field.
The store SHALL reject changes to a saved code and the editor SHALL show it read-only.
The editor SHALL replace alias controls with a description that preserves case, punctuation and line breaks and treats blank input as absent.
It SHALL display uppercase codes during typing and paste and bring errors into view beside the affected controls.
Cancelling SHALL discard project changes without publishing them.

A double tap on the same working palette project or the corresponding accessibility action SHALL open its editor directly.
A single tap SHALL assign the selected time exactly once after ruling out a double tap.
A stationary hold on an editable project SHALL neither edit nor assign.
Scrolling, dragging and interrupted presses SHALL retain their existing behaviour.

#### Scenario: Edit from the palette
- **WHEN** a time range is pending and the user double-taps TDA2
- **THEN** the TDA2 form opens without assigning any time or queuing an activity edit
- **AND** saving or cancelling returns directly to the timeline with activity history intact

#### Scenario: Hold and then tap
- **WHEN** the user selects a range and holds a project still before releasing
- **THEN** no editor opens and the range remains unassigned
- **AND** one subsequent single tap assigns it once

#### Scenario: Create a project
- **WHEN** the user saves borealis for HAL with colour #4772E8 and description “North, Aurora”
- **THEN** BOREALIS appears once in alphabetical position among active non-favourites and reopens with the exact description and colour
- **AND** existing projects retain their relative order and stored positions and no alias fields appear

#### Scenario: Cancel a correction
- **WHEN** the user changes a description and colour and cancels the project
- **THEN** the palette, saved entries and project details retain the previous values

#### Scenario: Clear a description
- **WHEN** the user saves a whitespace-only description on an existing project
- **THEN** the project reopens with an empty description and existing activity notes are unchanged

### Requirement: Retire and restore a project
The user SHALL be able to deactivate and reactivate any project while retaining its identity, aliases, stored catalogue position and local favourite state.
The manager SHALL remain reachable when there are no active projects.

#### Scenario: Restore the last project
- **WHEN** the user deactivates the last active project
- **THEN** the empty palette offers a route to create or reactivate a project
- **AND** reactivating Domestic makes it available for a chore while a coffee break can remain empty

#### Scenario: Restore the original order
- **WHEN** the user deactivates Beta, creates Borealis and reactivates Beta
- **THEN** the stored catalogue still orders Alpha, Beta, Gamma and Borealis in that sequence
- **AND** with no favourites the working palette shows Alpha, Beta, Borealis and Gamma

## ADDED Requirements

### Requirement: Manage Android favourites offline

Projects SHALL offer an independent star toggle on each saved project row with a target of at least 48 dp, a visible on/off distinction independent of colour and accessible state and action labels identifying the code.
Android SHALL keep active results in working palette order and inactive results alphabetically by code within their own section, including during search and filtering.
Each toggle SHALL persist immediately on this installation, independently of project editing.
A new installation SHALL start without favourites.
Changing favourites SHALL preserve stored project data, selection, date, grid zoom and visible time, bookings and activity Undo and Redo.
It SHALL leave pending edits, operation identifiers and automatic delivery deadlines unchanged.

#### Scenario: Star a search result offline
- **WHEN** Dan searches for TDA2 in airplane mode, stars the matching row and closes Projects
- **THEN** the palette shows the favourite at the top without opening an editor or requiring Save
- **AND** the favourite survives rotation, day changes and an offline cold start
- **AND** no sync work is added or rescheduled

#### Scenario: Unstar a project
- **WHEN** Dan removes the star from TDA2 while TDA1 remains a favourite
- **THEN** TDA2 returns to its alphabetical position among the remaining ordinary projects
- **AND** tapping the row outside the star still opens the editor

#### Scenario: Fail to persist a preference
- **WHEN** a star change cannot be saved
- **THEN** the previous order and star state remain visible with a recoverable error and a way to retry
- **AND** project editing and local bookings stay available

#### Scenario: Clear installation data
- **WHEN** a new Android installation bootstraps from the same catalogue as a phone with favourites
- **THEN** the new installation starts with alphabetical order and no stars
