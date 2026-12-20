## MODIFIED Requirements

### Requirement: Display a scrollable sample day
Normal launch SHALL open the current local date offline with its stored allocations and show the full date and local save status.
An explicit debug launch SHALL provide an isolated, labelled sample day.
Both modes SHALL provide a vertical quarter-hour grid, distinct hour marks and a single lane of editable allocations.

#### Scenario: Open the working day
- **WHEN** the user launches normally without connectivity
- **THEN** the timeline opens at 06:00 on the current local date and shows only that date’s saved entries after loading
- **AND** the sample badge and temporary-edit hint are absent

#### Scenario: Launch without connectivity
- **WHEN** the tester explicitly opens the debug sample in airplane mode
- **THEN** the screen identifies Friday 18 December 2026 as sample data and initially shows the morning from 06:00
- **AND** each hour contains four equally spaced quarter-hour intervals

#### Scenario: Inspect the end of the day
- **WHEN** the user scrolls to the bottom of a freshly opened sample day
- **THEN** the 24:00 boundary is visible and the time after the last sample entry at 17:45 is empty
- **AND** scrolling back reveals the same morning allocations without changes

### Requirement: Keep edits during the session
The working timeline SHALL retain the selected date across scrolling, zoom, palette changes and activity recreation.
A fresh process SHALL open today and restore earlier saved work when the user revisits its date.
The debug sample SHALL identify its edits as temporary and use isolated in-memory data.

#### Scenario: Review an edit at another scale
- **WHEN** the user adds Alpha at 12:15, zooms from 100% to 175% and scrolls away and back
- **THEN** the same entry appears exactly once at the same time

#### Scenario: Start a fresh session
- **WHEN** the tester relaunches the debug sample after editing it
- **THEN** the original eight entries appear on the sample day
- **AND** the normal timeline retains its own saved data even if its date matches the sample date

### Requirement: Undo the last committed edit
The app SHALL offer one session-only Undo for the most recent successful creation, move, resize, shared adjustment, detail change or confirmed deletion.
Undo SHALL restore the entire prior ordered day including IDs and descriptions, consume the undo opportunity and retain the current view settings.
A failed, cancelled or unchanged edit SHALL leave the prior undo opportunity intact.
Undo on the working timeline SHALL save the restored day atomically.
The opportunity to undo SHALL survive activity recreation but expire on process restart or a change of displayed date.

#### Scenario: Undo both sides at once
- **WHEN** the user moves the Alpha/Beta boundary from 11:00 to 11:15, zooms and invokes Undo once
- **THEN** Alpha ends and Beta starts at 11:00 with both original descriptions and the new zoom retained
- **AND** Undo is unavailable until another successful edit

#### Scenario: Recover a deletion after an invalid drop
- **WHEN** the user confirms deletion of Admin, attempts to drop Alpha onto the occupied 09:00 meeting and invokes Undo
- **THEN** the original Admin entry returns at 10:15–10:30 with description Email

#### Scenario: Replace history and start fresh
- **WHEN** the user creates Alpha at 12:15, changes its description and undoes the change
- **THEN** the created entry remains with an empty description
- **AND** restarting normally on the same date retains that entry with its empty description and Undo unavailable

#### Scenario: Undo fails to save
- **WHEN** the user invokes Undo and the storage transaction rolls back
- **THEN** the latest committed edit remains visible with a failure message and the undo opportunity remains available

## ADDED Requirements

### Requirement: Navigate working days offline
The working timeline SHALL offer accessible Previous, Next and Today controls and a date picker on the displayed date without connectivity.
Each date SHALL be editable with the same grid and project palette.
The debug sample SHALL remain fixed to its sample date.

#### Scenario: Step through calendar boundaries
- **WHEN** the user taps Previous on 1 January
- **THEN** the timeline shows 31 December of the preceding year even if that day is empty
- **AND** Next returns to 1 January without creating any records

#### Scenario: Pick a date and return to today
- **WHEN** the user taps the date, selects 29 February 2028 and saves Alpha at 09:00
- **THEN** the entry belongs to 29 February in the displayed calendar regardless of device zone
- **AND** Today returns to the device’s current local date and reopening the selected date shows Alpha exactly once

#### Scenario: Leave a day and return after restart
- **WHEN** the user edits yesterday, waits for save and restarts the process offline
- **THEN** the timeline opens today and Previous shows yesterday’s committed work with Undo unavailable
- **AND** editing the same time today leaves yesterday unchanged

#### Scenario: Preserve view settings and isolate transient state
- **WHEN** the user changes date with the bottom palette at 150% and a range highlighted
- **THEN** the visible time, zoom and palette position remain stable while the range, handles and Undo are cleared
- **AND** cancelling the picker or choosing the current selection instead preserves the existing day and its Undo opportunity
