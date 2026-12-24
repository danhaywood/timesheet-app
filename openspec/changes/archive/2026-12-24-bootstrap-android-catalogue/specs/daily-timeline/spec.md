## MODIFIED Requirements

### Requirement: Display a scrollable sample day
After setup or migration, normal launch SHALL open the current local date offline with its stored allocations and show the selected date and local save status.
The complete date SHALL be available in the picker and accessible label even when the visible button uses an abbreviated date.
An explicit debug launch SHALL provide an isolated, labelled sample day.
Both modes SHALL provide a vertical quarter-hour grid, distinct hour marks and a main lane of editable allocations with secondary lanes for concurrent work.

#### Scenario: Open the working day
- **WHEN** the user launches an established working installation without connectivity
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
The working timeline SHALL retain the selected date across scrolling, zoom, palette scrolling and activity recreation.
A fresh process with an established working store SHALL open today and restore earlier saved work when the user revisits its date.
The debug sample SHALL identify its edits as temporary and use isolated in-memory data.

#### Scenario: Review an edit at another scale
- **WHEN** the user adds Alpha at 12:15, zooms from 100% to 125% and scrolls away and back
- **THEN** the same entry appears exactly once at the same time

#### Scenario: Start a fresh session
- **WHEN** the tester relaunches the debug sample after editing it
- **THEN** the original eight entries appear on the sample day
- **AND** the normal timeline retains its own saved data even if its date matches the sample date
