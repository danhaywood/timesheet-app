## MODIFIED Requirements

### Requirement: Inspect server work without editing

Server SHALL clearly identify the day as read-only and allow inspection of timed work inside and outside the grid using the downloaded catalogue.
Server SHALL use the same stable lane assignments as Local and divide each group width evenly across its lanes.
It SHALL show details where space permits and expose the overlap, origin and full booking details accessibly regardless of colour or available width.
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

#### Scenario: Compare concurrent work

- **WHEN** the user switches from Local to a downloaded day with three concurrent activities and an isolated fourth
- **THEN** the three lanes have equal width, the fourth uses the full grid and date, zoom and scroll position are preserved
- **AND** the user can inspect each UUID at minimum zoom by touch or TalkBack without writing to local storage, pending work or history

#### Scenario: Inspect a clash across the grid edge

- **WHEN** an early server booking intersects a visible booking after 05:00
- **THEN** the overlap is indicated on the visible day and Off grid retains the early booking with its exact times
- **AND** returning to Local restores its own warnings and editing controls
