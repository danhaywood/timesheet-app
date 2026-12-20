## MODIFIED Requirements

### Requirement: Identify projects and allocations
The working timeline SHALL keep the active project palette accessible as the grid scrolls and allow every active project to be reached in catalogue order.
The original isolated debug sample SHALL retain its original six named projects with distinct colours and exclude project management.
Working and sample timelines SHALL show only a right-hand palette without a position switch.
Each project SHALL have a taller cell than the previous 48 dp minimum, with its colour filling the cell, a contrasting name and a visible non-colour cue when pressed or dragged.
The palette SHALL preserve range assignment by tap, drag-to-create and access to project management in working mode.
Each allocation SHALL show its matching colour and a readable project name wherever it fits and expose a separate semantics node with the project, start, end and any description.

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
- **AND** long names remain available in full through accessibility labels

### Requirement: Keep edits during the session
The working timeline SHALL retain the selected date across scrolling, zoom, palette scrolling and activity recreation.
A fresh process SHALL open today and restore earlier saved work when the user revisits its date.
The debug sample SHALL identify its edits as temporary and use isolated in-memory data.

#### Scenario: Review an edit at another scale
- **WHEN** the user adds Alpha at 12:15, zooms from 100% to 125% and scrolls away and back
- **THEN** the same entry appears exactly once at the same time

#### Scenario: Start a fresh session
- **WHEN** the tester relaunches the debug sample after editing it
- **THEN** the original eight entries appear on the sample day
- **AND** the normal timeline retains its own saved data even if its date matches the sample date

### Requirement: Assign a selected range to a project
A tap on a free slot SHALL select one quarter-hour and subsequent taps that change the range SHALL extend or shorten the selection from the first slot, including both tapped slots.
The app SHALL show the selected start, end and duration and retain them across scrolling and zoom.
Tapping the same pending slot or repeating the last endpoint of a multi-slot selection SHALL clear the selection without changing saved entries or either history.
A project tap SHALL commit one valid selected range as a single allocation with an empty description and clear the selection.
A project tap without a selection SHALL leave entries unchanged.

#### Scenario: Book a single slot
- **WHEN** the user taps 12:15 and then Alpha on the original day
- **THEN** exactly one Alpha entry occupies 12:15–12:30
- **AND** tapping another project without selecting time leaves that entry unchanged

#### Scenario: Select backwards and change zoom
- **WHEN** the user taps the free slots at 07:45 and 07:00 and zooms to 125%
- **THEN** the selection reads 07:00–08:00 for 60 minutes and no entry has changed
- **AND** tapping Beta books the whole hour once

#### Scenario: Protect existing entries
- **WHEN** a selection starts in the 10:00 break and the user taps the empty 12:15 slot across Admin and Beta
- **THEN** the app explains the conflict and retains only 10:00–10:15 as selected
- **AND** Cancel or Back clears the selection without booking time

#### Scenario: Switch to a drag
- **WHEN** the user selects 10:00 and then drags Alpha onto 12:15
- **THEN** the selection clears and only 12:15–12:30 is booked

#### Scenario: Cancel by tapping again
- **WHEN** the user taps the free 10:00 slot twice and then taps Alpha
- **THEN** the highlight and assignment prompt disappear and the gap stays empty
- **AND** selecting 07:00 then 07:45 then 07:30 shortens the range and another tap at 07:30 cancels it

### Requirement: Undo the last committed edit

The app SHALL support repeated Undo in reverse order for every successful changed creation, range assignment, gap fill, move, resize, shared adjustment, editor save and deletion in the displayed day’s session.
Each step SHALL restore the prior ordered allocations with their IDs, times, project links and descriptions while retaining current view settings.
Undo SHALL consume one step only after successful restoration and SHALL NOT add another Undo step.
Undo SHALL be disabled while a write is unresolved or history is empty.
Failed, cancelled and unchanged edits SHALL preserve the remaining steps.
History SHALL survive activity recreation, zoom, palette scrolling, totals and catalogue maintenance and expire when the displayed date changes or the process restarts.

#### Scenario: Walk back four edits
- **WHEN** the user creates TDA1 at 09:00–09:15, extends it to 10:00, adds Review and deletes it
- **THEN** successive Undo taps restore the annotated hour, the unannotated hour, the original quarter-hour and the empty day
- **AND** Undo becomes disabled and restarting preserves the empty day

#### Scenario: Undo both sides at once
- **WHEN** the user moves the Alpha/Beta boundary from 11:00 to 11:15, zooms and invokes Undo once
- **THEN** Alpha ends and Beta starts at 11:00 with both original descriptions and the new zoom retained
- **AND** any earlier steps remain available

#### Scenario: Recover a deletion after an invalid drop
- **WHEN** the user deletes Admin, attempts to drop Alpha onto the occupied 09:00 meeting and invokes Undo
- **THEN** the original Admin entry returns at 10:15–10:30 with description Email

#### Scenario: Continue after Undo
- **WHEN** the user creates an entry, adds a note, undoes the note and extends the entry
- **THEN** the next two Undo taps reverse the extension and creation in that order

#### Scenario: Retain the stack through recreation
- **WHEN** the user creates an entry, edits its description, scrolls the palette, opens and closes Totals and recreates the Android activity
- **THEN** Undo can still reverse the description and then creation
- **AND** a process restart instead preserves the last saved state with Undo disabled

#### Scenario: Undo fails to save
- **WHEN** the user invokes Undo and the storage transaction rolls back
- **THEN** the latest committed edit remains visible with a failure message and the same step remains available after recovery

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
- **WHEN** the user changes date at 150% and a range highlighted
- **THEN** the visible time, zoom and palette position remain stable while the range, handles, Undo and Redo are cleared
- **AND** cancelling the picker or choosing the current selection instead preserves the existing day and its full Undo and Redo history

#### Scenario: Page without losing compression
- **WHEN** the user selects 25%, edits a day and taps Next after saving
- **THEN** the next day opens at 25% with empty Undo history
- **AND** returning to the original day shows its saved edit with Undo disabled

### Requirement: Preserve work through project changes
All dates SHALL display the current name and colour for each allocation’s project UUID, including inactive projects.
Only active projects SHALL be available for new assignments or reassignment.
The user SHALL be able to retain an inactive assignment when correcting notes or times and to replace it with an active project.
Project edits SHALL preserve the selected date, zoom, visible time, palette placement and the entire allocation Undo and Redo history.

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

#### Scenario: Rebind older steps
- **WHEN** the user edits an Alpha note, reassigns the entry to Beta, renames Alpha to Atlas and retires it
- **THEN** two Undo taps restore the assignment and then the old note using the current inactive Atlas project

#### Scenario: Redo after project maintenance
- **WHEN** the user reassigns Alpha to Beta, undoes the change, renames Beta to Beacon, deactivates Beacon and taps Redo
- **THEN** the original Beta UUID is restored with the current Beacon name and colour
- **AND** Beacon stays inactive and unavailable for new assignments

### Requirement: Share header space and keep controls accessible

At default display and text settings in Pixel 6 Pro portrait, Previous, the date picker button, Next, minus, the slider and plus SHALL share one row.
Today, the zoom percentage, reset, Undo and Redo SHALL remain directly accessible without opening a menu.
Controls SHALL have accessible names and distinct touch targets of at least 48 dp in each dimension.
When controls cannot fit, the zoom group SHALL wrap without clipping or overlapping navigation.

#### Scenario: Operate the compact header
- **WHEN** the user moves the slider between its limits and taps the date at standard Pixel portrait size
- **THEN** the selected day has not changed and the picker shows the complete date
- **AND** tapping the percentage after dismissing the picker restores 100%

#### Scenario: Use large text
- **WHEN** a narrow viewport or enlarged font leaves insufficient room for the combined controls
- **THEN** the user can still page, choose a date, return to Today, adjust zoom, reset and invoke available Undo and Redo steps with TalkBack

#### Scenario: Find both history controls
- **WHEN** the user visits the working or sample header with no history
- **THEN** adjacent standard Undo and Redo icons are visible, disabled and labelled for accessibility
- **AND** after one successful creation only Undo is enabled and after undoing it only Redo is enabled

### Requirement: Select tightly spaced times precisely

The grid SHALL retain true time boundaries at all scales and offer labelled selection without precision dragging.
When a tap could target several compressed entries or empty slots, the app SHALL offer individually selectable candidates in time order with full times and project names for occupied intervals.
Dismissing the chooser SHALL leave the day unchanged.
Hour labels SHALL remain legible without overlapping and the right-hand palette SHALL scroll independently of the grid.

#### Scenario: Choose a short entry at 25%
- **WHEN** a tap covers a free 10:00 quarter-hour, Admin at 10:15 and Beta starting at 10:30
- **THEN** selecting Admin opens its editor and selecting 10:00 instead selects only the empty quarter-hour
- **AND** neither action commits an edit or consumes Undo

### Requirement: Show complete project names in the activity editor

The Android activity editor SHALL use enough width to show each starter ECP project name on one line in Pixel 6 Pro portrait at default text and display sizes.
The editor SHALL preserve the full name, chosen text size and accessible touch targets as available width changes.

The editor SHALL show the draft project in one labelled drop-down and reveal the scrollable choices only on demand.
The menu SHALL identify the selected option without relying on colour and offer active projects in palette order.
Changing the draft project SHALL preserve the draft times and notes and require Save to commit.

#### Scenario: Select each ECP project
- **WHEN** the user opens an activity and selects each ECP project in turn
- **THEN** BA-CM (maint), BA-CM (admin), BA-CP-EINVFR, BA-CP-GRANim, BA-CS (incidents), BA-M-ESTUIX, DP-CM-PFMAIN and DP-CP-UPGDT each remain on one line without clipping or ellipses in the menu and the closed field

#### Scenario: Close the menu without committing
- **WHEN** the user changes times and notes, opens the project menu and presses Back
- **THEN** the menu closes with the editor and all draft fields intact
- **AND** choosing a different project and rotating the device preserves the complete draft without creating a history step

#### Scenario: Retain an inactive project
- **WHEN** the original project is inactive and no projects are active
- **THEN** the field shows its complete name and inactive status and the user can still save a note or time change

#### Scenario: Enlarge the text
- **WHEN** a project name exceeds the field or menu width at enlarged text sizes
- **THEN** the name wraps without truncation and every option remains reachable
- **AND** the user can reach the time controls, description and editor actions with the keyboard open

## ADDED Requirements

### Requirement: Redo undone edits in the displayed day

Each successful Undo SHALL make the displaced day available for Redo, most recently undone first.
Each successful Redo SHALL restore the exact ordered allocations, IDs, times, project links and notes in one step and make that step available to Undo again.
Only a new changed allocation edit committed after Undo SHALL clear the remaining Redo steps within a valid session.
Both histories SHALL survive zoom, scrolling, recreation, reports and catalogue maintenance and expire on a different date, incompatible refresh or process restart.
Each control SHALL be disabled when its own history is empty and both SHALL be disabled during active gestures, editing and unresolved writes.

#### Scenario: Recover a combined edit and deletion
- **WHEN** the user changes both endpoints, project and note in one save, deletes the activity and invokes Undo twice
- **THEN** the first Redo restores the combined change under the original ID and the second deletes it again
- **AND** the timeline announces deletion and another Undo restores the changed activity

#### Scenario: Take a different path after Undo
- **WHEN** the user undoes two edits, cancels a draft, submits an unchanged save and attempts an invalid overlap
- **THEN** both Redo steps remain available
- **AND** committing a different edit clears both Redo steps and retains earlier Undo steps

#### Scenario: Keep Redo through interruptions
- **WHEN** the user undoes a move, changes zoom, opens Totals, recreates the activity and returns to the timeline
- **THEN** Redo restores the moved entry without resetting zoom
- **AND** undoing again and changing dates clears both histories even on returning to the original date

#### Scenario: Restart after Undo
- **WHEN** the process restarts after a successful Undo
- **THEN** the saved day reflects Undo and neither history is available
