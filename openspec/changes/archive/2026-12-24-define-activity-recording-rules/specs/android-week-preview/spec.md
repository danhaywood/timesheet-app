## MODIFIED Requirements

### Requirement: Inspect server work without editing

Server SHALL clearly identify the day as read-only and allow inspection of timed work inside and outside the grid using the downloaded catalogue.
It SHALL omit the palette, local totals, maintenance, Undo, Redo and every editing gesture or accessibility action.

#### Scenario: Inspect an activity

- **WHEN** Dan selects a short booking at low zoom or a booking ending at midnight
- **THEN** he can inspect its complete project code, start, end, duration, notes and all linked ticket numbers
- **AND** ambiguous taps offer an accessible choice of activities
- **AND** tapping gaps, dragging or long pressing cannot open an editor or alter an entry

#### Scenario: Account for work outside the grid

- **WHEN** the server day contains timed activities outside the grid
- **THEN** a labelled list exposes those activities and their durations without inventing time slots
- **AND** only a validated day with no activities shows an empty-day message
