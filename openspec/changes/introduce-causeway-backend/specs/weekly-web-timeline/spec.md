## ADDED Requirements

### Requirement: Connected weekly view
The connected editor SHALL show an authorised owner's Monday–Sunday week with navigation, refresh, project colours and daily, weekly and project totals calculated from exact durations.
It SHALL distinguish unscheduled work from timed work and keep all intervals accessible.
The standalone preview SHALL remain independent.

#### Scenario: Browse the demo data
- **WHEN** the operator opens the week of 14 December 2026 and switches between Dan, Seb and Andi
- **THEN** Dan shows 09:00–09:45, Seb shows 1.50 h without an invented interval and Andi shows 05:55–09:30
- **AND** each owner sees only their own entries and each activity counts once regardless of ticket count

#### Scenario: Preserve exact totals and historical projects
- **WHEN** Andi has 88, 81, 52 and 28 minutes on the same day for a project later deactivated
- **THEN** the day, week and project show 249 minutes or 4.15 h when these are the only entries
- **AND** the project remains identifiable on the entries and unavailable for new bookings

#### Scenario: Navigate safely
- **WHEN** an earlier week's response arrives after the operator has changed week or owner
- **THEN** it cannot replace the current selection
- **AND** a failed load offers retry without displaying sample data or a misleading empty week

### Requirement: Edit a working day
The operator SHALL be able to create, correct and delete bookings, adjust adjacent timed entries and cancel drafts using keyboard-accessible controls.
The editor SHALL respect each owner's precision and preserve unsaved input on errors.

#### Scenario: Round trip through both views
- **WHEN** the operator creates a project and activity in Wicket and refreshes Compose
- **THEN** the project and activity are visible
- **AND** changing notes and saving in Compose updates the same activity on Wicket refresh without changing its exact duration

#### Scenario: Book an empty day
- **WHEN** the operator records Dan's 23:45–24:00 activity on an empty date
- **THEN** the quarter hour appears on that date and survives reload
- **AND** cancelling a correction leaves it intact while confirming deletion removes it from both views and totals

#### Scenario: Respect owner inputs
- **WHEN** the operator creates Seb's unscheduled 1.50 h booking and attempts to correct it to 1.25 h
- **THEN** the form shows the half-hour rule and retains the attempted input while the saved booking stays at 1.50 h
- **AND** Andi's 05:55–09:30 booking can be edited with both endpoints preserved to the minute

#### Scenario: Resolve overlapping edits
- **WHEN** another session saves 10:00–11:00 while the operator drafts 10:30–11:30 for the same owner
- **THEN** the editor shows both intervals and retains the draft for correction or explicit discard
- **AND** submitting 11:00–11:30 against refreshed data succeeds

### Requirement: Client ticket capture
The editor SHALL offer tickets from all projects of the activity's client, allow new ticket numbers, explicit removal and incomplete DSP capture, and show updated readiness.

#### Scenario: Share a ticket across projects
- **WHEN** the operator selects a DSP ticket used on TDA1 for a TDA2 booking and adds a new DSP number
- **THEN** both links persist and ECP tickets are excluded
- **AND** missing allocations are flagged without blocking the save

#### Scenario: Remove the last ticket
- **WHEN** the operator explicitly clears all links from a DSP activity
- **THEN** its time remains and the editor shows the missing work item
