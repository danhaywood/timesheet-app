## ADDED Requirements

### Requirement: Calculate recorded and working time for the selected date

The app SHALL calculate Recorded offline from the sum of the selected day’s committed allocation durations in wall-clock minutes.
Each allocation SHALL contribute its exclusive end minus its start exactly once, with gaps contributing zero.
Work SHALL equal Recorded minus time assigned to the original Domestic project, identified by its UUID.

#### Scenario: Separate a gap from a recorded chore
- **WHEN** Alpha occupies 09:00–10:00, Beta occupies 10:15–11:00 and Domestic occupies 11:00–11:30
- **THEN** Recorded is 2h 15m and Work is 1h 45m
- **AND** the blank quarter-hour contributes to neither figure

#### Scenario: Review a day containing only Domestic
- **WHEN** the only allocation is Domestic from 23:45 to 24:00
- **THEN** Recorded is 15m and Work is 0m
- **AND** no part of the allocation contributes to the following day

#### Scenario: Review an empty day
- **WHEN** the selected day loads successfully with no allocations
- **THEN** Recorded and Work are both 0m and the breakdown explains that nothing has been recorded

### Requirement: Group recorded time by project identity

The breakdown SHALL show one row per project with recorded time in catalogue order, using its current name, colour and summed duration.
It SHALL include inactive projects with recorded time and identify inactivity and exclusion from Work in text.
The row durations SHALL sum to Recorded.

#### Scenario: Combine separate intervals and retain retired work
- **WHEN** Alpha has 45m and 30m in separate intervals, Beta has 15m and the user renames Alpha to Atlas and deactivates it
- **THEN** the rows show inactive Atlas with 1h 15m and Beta with 15m
- **AND** Recorded and Work both remain 1h 30m

#### Scenario: Rename Domestic and reuse the name
- **WHEN** the original Domestic project is renamed Home with 30m recorded and a new project named Domestic has 45m recorded
- **THEN** Recorded is 1h 15m and Work is 45m
- **AND** Home is identified as excluded from Work

### Requirement: Reflect committed edits and isolate dates

The app SHALL derive the summary from the same committed data as the selected working timeline and refresh it after successful edits, Undo and date changes.
Drafts, previews, cancelled actions and rolled-back writes SHALL leave the committed figures unchanged.
The app SHALL hide unavailable totals while loading or recovering from a read error and keep save and recovery controls accessible.

#### Scenario: Reassign and undo
- **WHEN** the user reassigns Beta’s 45m to Alpha on a day with 1h of Alpha and no other work
- **THEN** Alpha alone shows 1h 45m after save
- **AND** successful Undo restores Alpha at 1h and Beta at 45m with the same recorded total

#### Scenario: Move a shared boundary
- **WHEN** Alpha 09:00–10:00 and Domestic 10:00–11:00 are adjusted to meet at 10:15
- **THEN** after commit Recorded remains 2h and Work rises from 1h to 1h 15m
- **AND** the two project durations change together

#### Scenario: Recover a failed edit
- **WHEN** the only 30m entry is previewed at 45m and the resize fails to save
- **THEN** recovery actions remain available and the app never reports 45m as saved
- **AND** discarding the attempt leaves 30m while a successful retry produces 45m exactly once

#### Scenario: Switch days during slow reads
- **WHEN** the user steps rapidly from a populated day through another date to a day whose read fails
- **THEN** neither earlier date’s totals nor a zero total appear for the failed date
- **AND** a successful retry shows only the final date’s figures

### Requirement: Review totals without disturbing the timeline

The idle working timeline SHALL offer an accessible recorded duration that opens a read-only breakdown with the full selected date, both totals and project rows.
Review SHALL preserve the selected date, visible time, zoom, palette placement, allocations and Undo history.
Durations and complete project names SHALL be accessible without relying on colour.

#### Scenario: Inspect a long breakdown
- **WHEN** the user opens the breakdown at 150% zoom with the bottom palette and more rows than fit on screen
- **THEN** the user can scroll to the final project and read or hear its full name and duration
- **AND** dismissing the breakdown returns to the same view with the last allocation edit still available to undo
