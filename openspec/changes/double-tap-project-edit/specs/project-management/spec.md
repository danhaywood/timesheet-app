## MODIFIED Requirements

### Requirement: Manage projects offline

The working timeline SHALL provide access to a flat list of active and inactive projects in airplane mode.
The user SHALL be able to select a client at creation and edit a project's code, colour and optional description.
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
- **THEN** BOREALIS appears once at the end of the active list and reopens with the exact description and colour
- **AND** existing projects retain their order and no alias fields appear

#### Scenario: Cancel a correction
- **WHEN** the user changes a description, code and colour and cancels the project
- **THEN** the palette, saved entries and project details retain the previous values

#### Scenario: Clear a description
- **WHEN** the user saves a whitespace-only description on an existing project
- **THEN** the project reopens with an empty description and existing activity notes are unchanged
