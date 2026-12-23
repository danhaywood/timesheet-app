## MODIFIED Requirements

### Requirement: Identify projects and allocations
The working timeline SHALL keep the active project palette accessible as the grid scrolls and allow every active project to be reached in catalogue order.
The original isolated debug sample SHALL retain its original six named projects with distinct colours and exclude project management.
Working and sample timelines SHALL show only a right-hand palette without a position switch.
Each project SHALL have a taller cell than the previous 48 dp minimum, with its colour filling the cell, a contrasting label and a visible non-colour cue when pressed or dragged.
The palette SHALL preserve range assignment by tap, drag-to-create and access to project management in working mode.
Working labels and accessibility text SHALL use the project code.
Each allocation SHALL show its matching colour and a readable project label wherever it fits and expose a separate semantics node with the project, start, end and any description.

#### Scenario: Identify work while scrolling
- **WHEN** the user scrolls on the sample day from the morning meeting to the afternoon
- **THEN** Alpha, Beta, Gamma, Delta, Admin and Domestic remain in the same palette positions
- **AND** both Alpha entries use the same project name and colour as the palette

#### Scenario: Inspect a short allocation without relying on colour
- **WHEN** the Admin allocation is visible at any zoom level
- **THEN** its name is readable inside its interval or through an accessible chooser when space is insufficient
- **AND** a Compose test can identify the entry independently of the palette by Admin, 10:15, 10:30 and Email

#### Scenario: Scan the right-hand palette
- **WHEN** the user opens a working or sample day in either theme
- **THEN** the right-hand project cells have at least 56 dp height, at most 2 dp between adjacent cells and label contrast of at least 4.5 to 1
- **AND** no Palette button or bottom row appears at any zoom

#### Scenario: Drag from the right
- **WHEN** the user drags Gamma left from the right-hand palette onto 23:45 on the original day
- **THEN** one Gamma entry occupies 23:45–24:00
- **AND** scrolling the palette alone creates no entry

#### Scenario: Use a longer palette
- **WHEN** more projects are active than fit on the screen
- **THEN** the user can scroll the palette independently and tap or drag the last project to assign time
- **AND** long labels remain available in full through accessibility labels

### Requirement: Preserve work through project changes
All dates SHALL display each allocation’s project code and current colour, including inactive projects.
Only active projects SHALL be available for new assignments or reassignment.
The user SHALL be able to retain an inactive assignment when correcting notes or times and to replace it with an active project.
Project edits SHALL preserve the selected date, zoom, visible time, palette placement and the entire allocation Undo and Redo history.

#### Scenario: Retire yesterday’s project
- **WHEN** the user changes the colour of ALPHA and deactivates it
- **THEN** yesterday’s ALPHA entry shows ALPHA with its new colour and unchanged times and notes
- **AND** neither palette nor another allocation’s editor offers ALPHA for assignment

#### Scenario: Correct earlier work
- **WHEN** the user edits the description and end time of an inactive ALPHA entry
- **THEN** the saved entry retains its original project code and indicates the inactive status in the editor
- **AND** the user can subsequently reassign it to an active project

#### Scenario: Undo after project maintenance
- **WHEN** the user reassigns an entry from ALPHA to BETA, deactivates ALPHA and invokes Undo
- **THEN** the entry returns to the original project code labelled ALPHA and ALPHA stays inactive
- **AND** the selected date, visible time, zoom and palette placement are unchanged

#### Scenario: Rebind older steps
- **WHEN** the user edits an ALPHA note, reassigns the entry to BETA, changes the colour of ALPHA and retires it
- **THEN** two Undo taps restore the assignment and then the old note using the current inactive ALPHA project

#### Scenario: Redo after project maintenance
- **WHEN** the user reassigns ALPHA to BETA, undoes the change, changes the colour of BETA, deactivates BETA and taps Redo
- **THEN** the original BETA code is restored with the current colour
- **AND** BETA stays inactive and unavailable for new assignments

### Requirement: Select tightly spaced times precisely

The grid SHALL retain true time boundaries at all scales and offer labelled selection without precision dragging.
When a tap could target several compressed entries or empty slots, the app SHALL offer individually selectable candidates in time order with full times and project codes in working mode and sample labels in sample mode for occupied intervals.
Dismissing the chooser SHALL leave the day unchanged.
Hour labels SHALL remain legible without overlapping and the right-hand palette SHALL scroll independently of the grid.

#### Scenario: Choose a short entry at 25%
- **WHEN** a tap covers a free 10:00 quarter-hour, Admin at 10:15 and Beta starting at 10:30
- **THEN** selecting Admin opens its editor and selecting 10:00 instead selects only the empty quarter-hour
- **AND** neither action commits an edit or consumes Undo

## REMOVED Requirements

### Requirement: Show complete project names in the activity editor

**Reason**: Project codes identify the choices.
**Migration**: Preserve the existing layout and selection behaviour with code labels.

## ADDED Requirements

### Requirement: Show complete project codes in the activity editor

The Android activity editor SHALL use enough width to show each starter ECP project code on one line in Pixel 6 Pro portrait at default text and display sizes.
The editor SHALL preserve the full code, chosen text size and accessible touch targets as available width changes.

The editor SHALL show the draft project in one labelled drop-down and reveal the scrollable choices only on demand.
The menu SHALL identify the selected option without relying on colour and offer active projects in palette order.
Changing the draft project SHALL preserve the draft times and notes and require Save to commit.

#### Scenario: Select each ECP project
- **WHEN** the user opens an activity and selects each ECP project in turn
- **THEN** all eight starter ECP codes including BA-CM (MNT) and BA_CM (ADM) each remain on one line without clipping or ellipses in the menu and the closed field

#### Scenario: Close the menu without committing
- **WHEN** the user changes times and notes, opens the project menu and presses Back
- **THEN** the menu closes with the editor and all draft fields intact
- **AND** choosing a different project and rotating the device preserves the complete draft without creating a history step

#### Scenario: Retain an inactive project
- **WHEN** the original project is inactive and no projects are active
- **THEN** the field shows its complete code and inactive status and the user can still save a note or time change

#### Scenario: Enlarge the text
- **WHEN** a project code exceeds the field or menu width at enlarged text sizes
- **THEN** the code wraps without truncation and every option remains reachable
- **AND** the user can reach the time controls, description and editor actions with the keyboard open
