## MODIFIED Requirements

### Requirement: Preserve work through project changes
All dates SHALL display the current name and colour for each allocation’s project code, including inactive projects.
Only active projects SHALL be available for new assignments or reassignment.
The user SHALL be able to retain an inactive assignment when correcting notes or times and to replace it with an active project.
Project edits SHALL preserve the selected date, zoom, visible time, palette placement and the entire allocation Undo and Redo history.

#### Scenario: Retire yesterday’s project
- **WHEN** the user renames Alpha to Atlas, changes its colour and deactivates it
- **THEN** yesterday’s Alpha entry shows Atlas with its new colour and unchanged times and notes
- **AND** neither palette nor another allocation’s editor offers Atlas for assignment

#### Scenario: Correct earlier work
- **WHEN** the user edits the description and end time of an inactive Atlas entry
- **THEN** the saved entry retains its original project code and indicates the inactive status in the editor
- **AND** the user can subsequently reassign it to an active project

#### Scenario: Undo after project maintenance
- **WHEN** the user reassigns an entry from Alpha to Beta, renames Alpha to Atlas, deactivates Atlas and invokes Undo
- **THEN** the entry returns to the original project code labelled Atlas and Atlas stays inactive
- **AND** the selected date, visible time, zoom and palette placement are unchanged

#### Scenario: Rebind older steps
- **WHEN** the user edits an Alpha note, reassigns the entry to Beta, renames Alpha to Atlas and retires it
- **THEN** two Undo taps restore the assignment and then the old note using the current inactive Atlas project

#### Scenario: Redo after project maintenance
- **WHEN** the user reassigns Alpha to Beta, undoes the change, renames Beta to Beacon, deactivates Beacon and taps Redo
- **THEN** the original Beta code is restored with the current Beacon name and colour
- **AND** Beacon stays inactive and unavailable for new assignments

### Requirement: Edit tickets with the activity draft

Quick entry by palette, range or gap fill SHALL save untagged time immediately without opening the editor.
The activity editor SHALL place optional Tickets below Project and preserve time, project, note, selected links and pending details through recreation.
Save SHALL commit the full draft as one operation and Cancel or Back from the editor SHALL discard it.
One-tap Delete SHALL apply to the saved activity alone and discard pending edits.

#### Scenario: Preserve quick entry and cancel a draft
- **WHEN** the user assigns a free hour to TDA1, opens it, adds a new ticket, changes both endpoints and notes, and rotates
- **THEN** the whole draft remains available and Cancel leaves the original untagged hour and history intact

#### Scenario: Restore links through history
- **WHEN** the user changes the project, times, notes and tags together and deletes the activity with a further ticket still in draft
- **THEN** one Undo restores the saved fields and ticket numbers without the unsaved ticket
- **AND** another Undo restores all original fields and two Redo steps reapply the edit and deletion without duplicating tickets
