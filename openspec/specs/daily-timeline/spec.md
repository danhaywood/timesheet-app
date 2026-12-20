# Daily timeline

## Purpose

Show and edit a selected local day offline while keeping a separate sample for timeline demonstrations.
## Requirements
### Requirement: Display a scrollable sample day
Normal launch SHALL open the current local date offline with its stored allocations and show the full date and local save status.
An explicit debug launch SHALL provide an isolated, labelled sample day.
Both modes SHALL provide a vertical quarter-hour grid, distinct hour marks and a single lane of editable allocations.

#### Scenario: Open the working day
- **WHEN** the user launches normally without connectivity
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

### Requirement: Preserve time placement and gaps
The timeline SHALL align each allocation with its start and end boundaries and leave unallocated intervals empty at every zoom level.

#### Scenario: Compare a meeting, a break and a short entry
- **WHEN** the morning of the unedited sample day is visible
- **THEN** the Alpha architecture meeting occupies four intervals from 09:00 to 10:00
- **AND** the interval from 10:00 to 10:15 contains no allocation
- **AND** Admin occupies exactly 10:15 to 10:30 and meets Beta at 10:30 without a gap or overlap

#### Scenario: Distinguish an explicit domestic activity from a break
- **WHEN** the user views midday on the unedited sample day
- **THEN** the grid remains empty from 12:15 to 12:30 and shows Domestic from 12:30 to 13:00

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

### Requirement: Compare timeline scales
The user SHALL be able to zoom the vertical grid continuously from 50% to 300% by pinching, with a fresh session at 100%.
The screen SHALL replace Overview and Detail with a continuous slider between labelled zoom out and zoom in buttons, a visible current percentage and an accessible reset action.
Zoom SHALL scale quarter-hour heights proportionally while keeping the header, palette and text sizes fixed.
Zoom SHALL preserve the anchor time within one pixel unless scrolling must stop at a day boundary.

#### Scenario: Enlarge a time between presets
- **WHEN** the user spreads two fingers centred on 11:00 from 100% to 125% away from either day boundary
- **THEN** the quarter-hours grow by a quarter and 11:00 stays under the midpoint
- **AND** releasing keeps 125% and leaves allocations unchanged

#### Scenario: Adjust zoom with the slider
- **WHEN** the user drags the slider to 125% away from the day boundaries
- **THEN** the grid scales around the viewport centre and the percentage reads 125%
- **AND** the slider follows changes made by pinching, stepping and resetting

#### Scenario: Zoom with one hand
- **WHEN** the user presses plus at 125% and then minus
- **THEN** zoom goes to 150% and then 100%, keeping the time at the viewport centre fixed where possible
- **AND** each button moves to the next stop in its direction among 50%, 100%, 150%, 200% and 300%

#### Scenario: Reach a limit
- **WHEN** the user pinches beyond either zoom limit
- **THEN** the percentage stops at that limit and the button for continuing past it is disabled
- **AND** zooming out near 05:00 or 24:00 stops scrolling at the nearest valid offset if the anchor cannot be retained

#### Scenario: Reset while reviewing the afternoon
- **WHEN** the user double-taps 14:00 on the time axis at 200%
- **THEN** the grid returns to 100% with 14:00 at the tapped height where possible
- **AND** the accessible reset control offers the same scale using the viewport centre

#### Scenario: Interrupt a move with a pinch
- **WHEN** a second finger touches the grid during a pending long press or a move or resize preview
- **THEN** the pending edit clears and the fingers can zoom
- **AND** lifting either finger and then the other leaves the editor closed and all committed entries unchanged

#### Scenario: Interrupt a palette drag
- **WHEN** a second finger touches during a palette drag and both fingers lift
- **THEN** the preview clears without creating an entry or starting a zoom

### Requirement: Distinguish core hours
The timeline SHALL lightly shade 05:00–06:00 and 19:00–24:00 at every zoom level while keeping all 76 quarter-hours equally editable.

#### Scenario: Work across a core boundary
- **WHEN** the user scrolls up from 06:00, drops Alpha at 05:00 and extends it to 06:15
- **THEN** one allocation spans the shaded and unshaded intervals

#### Scenario: Inspect the evening
- **WHEN** the user scrolls to 19:00
- **THEN** the shading begins at 19:00 and continues to midnight

### Requirement: Create an allocation from the palette
The user SHALL be able to drag any palette project into a free visible quarter-hour at any zoom level to create exactly one 15-minute allocation with an empty description.

#### Scenario: Drop inside a gap after scrolling
- **WHEN** the user zooms to 150% and scrolls to midday and drops Alpha inside the gap between 12:15 and 12:30
- **THEN** one new Alpha allocation occupies 12:15–12:30
- **AND** Beta still ends at 12:15 and Domestic still starts at 12:30

#### Scenario: Drop at the final slot boundary
- **WHEN** the user drops Gamma at 23:45 on the original sample day
- **THEN** Gamma starts at 23:45 and ends at 24:00

### Requirement: Distinguish scrolling from moving an allocation
A vertical swipe before long press SHALL scroll without editing.
A long press followed by a drag SHALL move the allocation to a snapped start while preserving its identity, duration, project and description.

The app SHALL highlight the held allocation and explain how to move or resize it before the user starts dragging.

#### Scenario: Hold without moving
- **WHEN** the user long-presses Admin without moving
- **THEN** the card is highlighted and the header explains that dragging moves it and releasing exposes resize handles
- **AND** release clears the highlight, shows the handles and leaves the allocation unchanged

#### Scenario: Swipe over a card
- **WHEN** the user swipes up immediately over a visible card at 150%
- **THEN** later times come into view without opening an editor or changing any entry

#### Scenario: Move across occupied time to a free slot
- **WHEN** the user holds Admin at 10:15–10:30 at 50% and drags it past Beta to 12:15
- **THEN** the same Admin entry with description Email occupies 12:15–12:30
- **AND** its original slot is empty and Beta is unchanged

### Requirement: Resize either endpoint
The user SHALL be able to expose distinct start and end handles by holding and releasing an allocation, including a single-slot entry, and drag either handle while keeping the other endpoint fixed.

#### Scenario: Shorten Domestic from the start
- **WHEN** the user drags the upper handle of Domestic from 12:30 to 12:45
- **THEN** Domestic occupies 12:45–13:00 and Delta remains at 13:00

#### Scenario: Extend a short allocation to meet a neighbour
- **WHEN** Alpha occupies 12:15–12:30, Domestic starts at 12:45 and the user drags Alpha's lower handle to 12:45
- **THEN** Alpha occupies 12:15–12:45 and Domestic is unchanged

### Requirement: Preview and validate time edits
Drag creation, moves, independent resizes and shared boundary changes SHALL preview the candidate times before release and commit only valid placements on release.
Each allocation SHALL start and end on quarter-hour boundaries within 05:00–24:00 and last at least 15 minutes.
Allocations MAY share an endpoint but SHALL NOT overlap.
An invalid candidate SHALL show a reason and leave all committed entries unchanged on release.

#### Scenario: Preview a snapped endpoint
- **WHEN** the user drags the end of the 09:00 meeting closer to 10:15 than to 10:00
- **THEN** the preview shows 09:00–10:15 while the committed end remains 10:00
- **AND** release commits 10:15 without changing Admin

#### Scenario: Reject an overlapping resize
- **WHEN** the user tries to extend a new Alpha entry from 12:15–12:30 to 12:45 while Domestic starts at 12:30
- **THEN** the conflict is identified and both entries retain their original times

#### Scenario: Reject occupied destinations
- **WHEN** the user drops a new project or moves Admin into the 09:00–10:00 meeting
- **THEN** the app reports the overlap and preserves the complete day including Admin

#### Scenario: Reject a collapsed or out-of-day interval
- **WHEN** a resize would reduce Admin to zero duration or a move would put an endpoint outside the displayed day
- **THEN** the app indicates the violated limit and retains the previous interval

#### Scenario: Abandon a drag
- **WHEN** a gesture is cancelled or released outside the timeline lane
- **THEN** the preview disappears without creating, deleting or changing any entry

### Requirement: Edit details and delete an allocation
Tapping an allocation SHALL offer editing of its project and optional description and an explicit delete action requiring confirmation.

#### Scenario: Save changed details
- **WHEN** the user taps Admin, changes its project to Gamma and description to Follow-up, then saves
- **THEN** the same 10:15–10:30 entry shows Gamma's name and colour and exposes the updated description in its semantics

#### Scenario: Cancel a draft or deletion
- **WHEN** the user dismisses the editor without saving or cancels a deletion
- **THEN** the committed allocation retains all its original values

#### Scenario: Confirm deletion
- **WHEN** the user confirms deletion of Admin
- **THEN** 10:15–10:30 becomes empty and all other entries are unchanged

### Requirement: Keep edits during the session
The working timeline SHALL retain the selected date across scrolling, zoom, palette changes and activity recreation.
A fresh process SHALL open today and restore earlier saved work when the user revisits its date.
The debug sample SHALL identify its edits as temporary and use isolated in-memory data.

#### Scenario: Review an edit at another scale
- **WHEN** the user adds Alpha at 12:15, zooms from 100% to 175% and scrolls away and back
- **THEN** the same entry appears exactly once at the same time

#### Scenario: Start a fresh session
- **WHEN** the tester relaunches the debug sample after editing it
- **THEN** the original eight entries appear on the sample day
- **AND** the normal timeline retains its own saved data even if its date matches the sample date

### Requirement: Assign a selected range to a project
A tap on a free slot SHALL select one quarter-hour and subsequent free-slot taps SHALL extend or shorten the selection from the first slot, including both tapped slots.
The app SHALL show the selected start, end and duration and retain them across scrolling and zoom.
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

### Requirement: Fill a bounded gap deliberately
The app SHALL offer Fill gap only inside a free interval between two allocations.
It SHALL preview the whole gap and require a project tap before saving.
Other gaps SHALL remain untouched.

#### Scenario: Fill the remainder of the morning
- **WHEN** Beta ends at 11:00, Domestic starts at 12:30 and the user selects 11:30 in the intervening empty interval and chooses Fill gap
- **THEN** 11:00–12:30 is highlighted without changing either neighbour
- **AND** tapping Gamma books that exact range while the 10:00 break stays empty

#### Scenario: Leave an open end unfilled
- **WHEN** the user taps 07:00 before the first entry or 20:00 after the last on the original day
- **THEN** only the tapped slot is selected and Fill gap is unavailable

### Requirement: Adjust a shared boundary
For touching entries the app SHALL offer a distinct shared control alongside independent resize handles.
Dragging it SHALL preview and commit both intervals together in 15-minute steps, preserving identities, projects, descriptions and outer endpoints.
A gap SHALL prevent shared adjustment.

#### Scenario: Transfer a quarter-hour
- **WHEN** the user drags the shared boundary of Alpha 10:30–11:00 and Beta 11:00–12:15 to 11:15
- **THEN** both proposed times appear before release with no committed change
- **AND** release saves Alpha 10:30–11:15 and Beta 11:15–12:15 together

#### Scenario: Reject or interrupt the transfer
- **WHEN** the user would shrink either neighbour below 15 minutes, releases outside the lane or interrupts the drag with a pinch
- **THEN** both entries retain their original values and the preview clears

#### Scenario: Preserve a break
- **WHEN** the user exposes the handles of the original 09:00–10:00 meeting
- **THEN** the 10:00 break has no shared handle and the meeting can still be resized independently

### Requirement: Undo the last committed edit
The app SHALL offer one session-only Undo for the most recent successful creation, move, resize, shared adjustment, detail change or confirmed deletion.
Undo SHALL restore the entire prior ordered day including IDs and descriptions, consume the undo opportunity and retain the current view settings.
A failed, cancelled or unchanged edit SHALL leave the prior undo opportunity intact.
Undo on the working timeline SHALL save the restored day atomically.
The opportunity to undo SHALL survive activity recreation but expire on process restart or a change of displayed date.

#### Scenario: Undo both sides at once
- **WHEN** the user moves the Alpha/Beta boundary from 11:00 to 11:15, zooms and invokes Undo once
- **THEN** Alpha ends and Beta starts at 11:00 with both original descriptions and the new zoom retained
- **AND** Undo is unavailable until another successful edit

#### Scenario: Recover a deletion after an invalid drop
- **WHEN** the user confirms deletion of Admin, attempts to drop Alpha onto the occupied 09:00 meeting and invokes Undo
- **THEN** the original Admin entry returns at 10:15–10:30 with description Email

#### Scenario: Replace history and start fresh
- **WHEN** the user creates Alpha at 12:15, changes its description and undoes the change
- **THEN** the created entry remains with an empty description
- **AND** restarting normally on the same date retains that entry with its empty description and Undo unavailable

#### Scenario: Undo fails to save
- **WHEN** the user invokes Undo and the storage transaction rolls back
- **THEN** the latest committed edit remains visible with a failure message and the undo opportunity remains available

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
- **WHEN** the user changes date with the bottom palette at 150% and a range highlighted
- **THEN** the visible time, zoom and palette position remain stable while the range, handles and Undo are cleared
- **AND** cancelling the picker or choosing the current selection instead preserves the existing day and its Undo opportunity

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
