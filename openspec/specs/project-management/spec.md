# Project management

## Purpose

Manage the project palette offline and find projects by familiar names while preserving earlier work.
## Requirements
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

### Requirement: Select one client for every project save

The offline editor and store SHALL require exactly one existing client on create and edit, including inactive projects.
For creation from the general project list and an unresolved legacy project the editor SHALL allow explicit selection, normalised substring search and inline client creation without losing the draft.
The editor SHALL explain before saving that client selection is permanent.
Once assigned, the editor SHALL show the current client name read-only and explain how to use another project for future work.
The store SHALL reject clearing or replacing that client code regardless of activity, ticket or session history.
Saving SHALL preserve existing project identity and allocation links.
Cancelling or failing a save SHALL preserve the previous assignment.

#### Scenario: Require explicit selection
- **WHEN** the user enters TDA3 and types part of DSP without selecting a result
- **THEN** saving is blocked with guidance to choose or add a client
- **AND** selecting DSP allows TDA3 to be saved and reopened offline with DSP selected

#### Scenario: Add a client inline
- **WHEN** the user enters a project code, colour and description, then adds and saves Acme in the picker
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

### Requirement: Choose and preview a project colour

The user SHALL be able to select hue and saturation on a wheel, adjust brightness and enter the same opaque colour as #RRGGBB without dragging.
The picker SHALL show a non-colour selection indicator and preview the project's code using the palette's contrasting text.
Invalid input SHALL show an inline error and prevent acceptance.

#### Scenario: Choose without dragging
- **WHEN** the user enters #123ABC and accepts the colour
- **THEN** the wheel, brightness and preview reflect that value and saving the project retains it after restart

#### Scenario: Discard a colour
- **WHEN** the user tries a wheel position, adjusts brightness and cancels the picker
- **THEN** the prior draft colour and unsaved description remain intact

#### Scenario: Correct invalid RGB
- **WHEN** the user enters #GG0000
- **THEN** the field explains the required format and the current colour stays unchanged

### Requirement: Find a project by a code or description

Project codes SHALL remain nonblank, globally unique across active and inactive projects after whitespace cleaning, locale-independent uppercasing and lowercase key comparison, and limited to 100 UTF-16 units after conversion.
Search SHALL match portions of codes and descriptions ignoring case and surrounding or repeated whitespace.
Descriptions SHALL be allowed to repeat.
The manager SHALL show each match once with its status, require explicit selection and exclude legacy names and hidden aliases from search and validation.

#### Scenario: Find two similarly described projects
- **WHEN** active TDA1 and inactive TDA2 both have the description “DSP support” and the user searches for “ dsp  SUPPORT ”
- **THEN** each appears once with its status and neither is automatically selected

#### Scenario: Reject a duplicate
- **WHEN** inactive STRASSE exists and the user submits “ Straße ” for another client
- **THEN** the duplicate warning appears by the project code and the draft is retained

#### Scenario: Ignore hidden aliases
- **WHEN** a retained alias is the only occurrence of “Northern” and the user searches for Northern
- **THEN** the hidden alias creates no match and does not prevent another project using the available code NORTHERN

#### Scenario: Search after upgrading
- **WHEN** TDA1 has the legacy name Mercury and Mercury occurs nowhere in its code or description
- **THEN** searching Mercury omits TDA1 and searching TDA1 shows it once by code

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
