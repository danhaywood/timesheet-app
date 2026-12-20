## MODIFIED Requirements

### Requirement: Identify projects and allocations
The working timeline SHALL keep the active project palette accessible as the grid scrolls and allow every active project to be reached in either layout.
The isolated debug sample SHALL retain its original six named projects with distinct colours and exclude project management.
A fresh session SHALL use the right-hand palette and offer a bottom position with the same project order, colours, tap and drag actions.
Each allocation SHALL show its project name and matching colour and expose a separate semantics node with the project, start, end and any description.

#### Scenario: Identify work while scrolling
- **WHEN** the user scrolls on the sample day from the morning meeting to the afternoon
- **THEN** Alpha, Beta, Gamma, Delta, Admin and Domestic remain in the same palette positions
- **AND** both Alpha entries use the same project name and colour as the palette

#### Scenario: Inspect a short allocation without relying on colour
- **WHEN** the Admin allocation is visible at any zoom level
- **THEN** its project name is legible inside its own interval
- **AND** a Compose test can identify the entry independently of the palette by Admin, 10:15, 10:30 and Email

#### Scenario: Switch palette while reviewing an edit
- **WHEN** the user switches to the bottom palette at 125% after adding Alpha at 12:15
- **THEN** the same active projects are reachable below the grid and the zoom and entries are unchanged
- **AND** switching back leaves the previous edit available to undo

#### Scenario: Drag upwards from the bottom
- **WHEN** the user drags Gamma upwards from the bottom palette onto 23:45 on the original day
- **THEN** one Gamma entry occupies 23:45–24:00
- **AND** scrolling the palette alone creates no entry

#### Scenario: Use a longer palette
- **WHEN** more projects are active than fit on the screen
- **THEN** the user can scroll either palette independently and tap or drag the last project to assign time
- **AND** long names remain available in full through accessibility labels

## ADDED Requirements

### Requirement: Preserve work through project changes
All dates SHALL display the current name and colour for each allocation’s project UUID, including inactive projects.
Only active projects SHALL be available for new assignments or reassignment.
The user SHALL be able to retain an inactive assignment when correcting notes or times and to replace it with an active project.
Project edits SHALL preserve the selected date, zoom, visible time, palette placement and the latest allocation Undo.

#### Scenario: Retire yesterday’s project
- **WHEN** the user renames Alpha to Atlas, changes its colour and deactivates it
- **THEN** yesterday’s Alpha entry shows Atlas with its new colour and unchanged times and notes
- **AND** neither palette nor another allocation’s editor offers Atlas for assignment

#### Scenario: Correct earlier work
- **WHEN** the user edits the description and end time of an inactive Atlas entry
- **THEN** the saved entry retains its original project UUID and indicates the inactive status in the editor
- **AND** the user can subsequently reassign it to an active project

#### Scenario: Undo after project maintenance
- **WHEN** the user reassigns an entry from Alpha to Beta, renames Alpha to Atlas, deactivates Atlas and invokes Undo
- **THEN** the entry returns to the original project UUID labelled Atlas and Atlas stays inactive
- **AND** the selected date, visible time, zoom and palette placement are unchanged
