## MODIFIED Requirements

### Requirement: Identify projects and allocations
The working timeline SHALL keep the active project palette accessible as the grid scrolls and show each active project exactly once, with favourites first and all remaining projects below.
Within each group Android SHALL sort by the complete displayed project code in ascending, locale-independent, case-insensitive text order with spaces and punctuation retained.
The palette SHALL indicate favourites visually and through accessibility without adding an interactive star to the tile.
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

#### Scenario: Scan active projects without favourites
- **WHEN** the catalogue supplies TDA1, BA_CM (MNT), BA_CM (ADM) and inactive TST26 on a phone with no favourites
- **THEN** the palette shows BA_CM (ADM), BA_CM (MNT) and TDA1 in that order regardless of display names and stored positions

#### Scenario: Assign a favourite
- **WHEN** Dan stars TDA2 followed by TDA1 with BA_CM (MNT) and BA_CM (ADM) also active
- **THEN** the palette shows TDA1, TDA2, BA_CM (ADM) and BA_CM (MNT) once each in that order
- **AND** tapping to assign, dragging to create and double-tapping to edit still act on the displayed project

### Requirement: Show complete project codes in the activity editor

The Android activity editor SHALL use enough width to show each starter ECP project code on one line in Pixel 6 Pro portrait at default text and display sizes.
The editor SHALL preserve the full code, chosen text size and accessible touch targets as available width changes.

The editor SHALL show the draft project in one labelled drop-down and reveal the scrollable choices only on demand.
The menu SHALL identify the selected option without relying on colour and offer active projects in the same favourites-first alphabetical order as the working palette.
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

#### Scenario: Choose a favourite while correcting an inactive booking
- **WHEN** the booking uses inactive TST26 and the active palette shows starred TDA2 followed by TDA1
- **THEN** the editor retains TST26 as the current inactive option and offers TDA2 before TDA1
- **AND** another booking cannot be assigned to TST26
