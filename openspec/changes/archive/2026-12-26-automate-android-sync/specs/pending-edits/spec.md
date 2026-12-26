## ADDED Requirements

### Requirement: Review outstanding work after automatic sync

Android SHALL retain attempted values and reasons for held edits across restarts.
Outstanding work SHALL distinguish waiting saves, actionable blocks and catalogue discrepancies across dates without counting retries, web corrections or reporting warnings as pending edits.

#### Scenario: Missing project affects one booking

- **WHEN** BA-M-ESTUIX is missing without deletion evidence and no booking depends on it
- **THEN** the project remains inspectable with zero pending edits and no timeline alert
- **WHEN** Dan books time against it and saves a booking against an available project on another day
- **THEN** the independent booking can upload and the blocked booking remains counted once
- **AND** after restart Dan can inspect its date, time, project, attempted values and reason and open the relevant editor

#### Scenario: Correct a blocked booking

- **WHEN** Dan selects a compatible verified project in the blocked booking editor and saves
- **THEN** Android preserves the prior attempt and submits any replacement with a fresh operation UUID and current preconditions
- **AND** only that booking changes project and no catalogue identity or historical reference is reassociated
- **AND** completion clears the superseded work without clearing unrelated warnings

#### Scenario: Avoid futile retries

- **WHEN** the server definitively rejects an invalid edit and subsequent passes see unchanged inputs and dependencies
- **THEN** the reason remains visible without repeated submission and unrelated eligible work proceeds
- **AND** a changed dependency or corrected input permits fresh comparison while an uncertain receipt still requires exact replay

#### Scenario: Keep reporting separate

- **WHEN** two distinct overlapping bookings have been acknowledged
- **THEN** the reporting warning remains inspectable with zero pending operations and does not schedule another upload
