# Daily timeline

## Purpose

Show and edit a selected local day offline while keeping a separate sample for timeline demonstrations.
## Requirements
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

### Requirement: Compare timeline scales
The user SHALL be able to zoom the vertical grid continuously from 25% to 150% by pinching, with a default of 100%.
The screen SHALL provide a continuous slider between labelled zoom out and zoom in buttons, a visible current percentage and an accessible reset action.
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
- **THEN** zoom goes to 150% and then 125%, keeping the time at the viewport centre fixed where possible
- **AND** each button moves to the next stop in its direction among 25%, 50%, 75%, 100%, 125% and 150%

#### Scenario: Reach a limit
- **WHEN** the user pinches or slides beyond either zoom limit
- **THEN** the percentage stops at that limit and the button for continuing past it is disabled
- **AND** zooming out near 05:00 or 24:00 stops scrolling at the nearest valid offset if the anchor cannot be retained

#### Scenario: Reset while reviewing the afternoon
- **WHEN** the user double-taps 14:00 on the time axis at 150%
- **THEN** the grid returns to 100% with 14:00 at the tapped height where possible
- **AND** the accessible reset control offers the same scale using the viewport centre

#### Scenario: Interrupt a move with a pinch
- **WHEN** a second finger touches the grid during a pending long press or a move or resize preview
- **THEN** the pending edit clears and the fingers can zoom
- **AND** lifting either finger and then the other leaves the editor closed and all committed entries unchanged

#### Scenario: Interrupt a palette drag
- **WHEN** a second finger touches during a palette drag and both fingers lift
- **THEN** the preview clears without creating an entry or starting a zoom

#### Scenario: Fit the whole day
- **WHEN** the grid at 25% is shorter than the viewport
- **THEN** scrolling stays at zero and 05:00 and 24:00 are visible
- **AND** touching below 24:00 creates no selection or allocation

#### Scenario: Restore scale after restart
- **WHEN** the user sets working zoom to 125% and restarts the app
- **THEN** Local and Server use 125% and a fresh sample starts at 100%
- **AND** resetting the working zoom restores 100% on subsequent launches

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

#### Scenario: Finish resizing
- **WHEN** the user releases a handle after a valid resize
- **THEN** the new interval is saved and the handles disappear without another tap

### Requirement: Preview and validate time edits
Drag creation, moves, independent resizes and shared boundary changes SHALL preview the candidate times before release and commit only valid placements on release.
Each allocation SHALL start and end on quarter-hour boundaries within 05:00–24:00 and last at least 15 minutes.
Allocations MAY share an endpoint and retain existing intersections.
Every manual change SHALL preserve or decrease the intersection duration of each unordered pair of UUIDs across the whole day, counting missing pairs as zero.
The same rule SHALL govern previews and saves for creation, selection, movement, independent resizing, shared boundaries and editor changes.
Free slots and bounded gaps SHALL account for the union of work in all lanes and protected early work.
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

#### Scenario: Correct in stages

- **WHEN** a user edits notes on an activity overlapping another by 30 minutes, then shortens the overlap to 15 minutes and finally removes it
- **THEN** each change can be saved and the warning clears only once the clash is gone
- **AND** deleting either affected booking also resolves that pair

#### Scenario: Reject a transferred clash

- **WHEN** moving an activity eliminates 30 minutes of overlap but creates 15 minutes with another UUID
- **THEN** preview explains the new conflict and release leaves the day unchanged

#### Scenario: Check both sides of a boundary

- **WHEN** A ends and B starts at 11:00 and C spans 11:00–11:15 alongside B
- **THEN** the shared control identifies the intended pair before applying any change
- **AND** moving the A and B boundary to 11:15 fails atomically because A would intersect C

#### Scenario: Find real empty space

- **WHEN** a 09:00–12:00 booking contains 10:00–11:00 and the next booking starts at 13:00
- **THEN** 11:15 is occupied for creation and range assignment
- **AND** Fill gap at 12:15 offers exactly 12:00–13:00

### Requirement: Edit details and delete an allocation

Opening an allocation SHALL offer a single draft for its times, project and description.
Save SHALL commit the validated fields together under the same ID and Cancel or Back SHALL discard the draft.
One tap on Delete SHALL submit deletion of the original entry without confirmation or saving draft values.
The editor SHALL close on success and the timeline SHALL announce deletion and expose Undo.
Pending submissions SHALL block repeat actions and failed writes SHALL offer recovery.

#### Scenario: Save changed details
- **WHEN** the user taps Admin, changes its project to Gamma and description to Follow-up, then saves
- **THEN** the same 10:15–10:30 entry shows Gamma's name and colour and exposes the updated description in its semantics

#### Scenario: Cancel a draft
- **WHEN** the user adjusts both times, changes project and notes and dismisses the editor
- **THEN** the committed allocation and the Undo history remain unchanged

#### Scenario: Delete with unsaved changes
- **WHEN** the user edits a draft for Admin and taps Delete once
- **THEN** successful deletion frees 10:15–10:30 without a confirmation dialog or changes to other entries
- **AND** Undo restores the original ID, times, project and Email description

#### Scenario: Recover from failed deletion
- **WHEN** deletion rolls back
- **THEN** the entry and history remain intact and the editor offers Retry or Discard
- **AND** successful retry removes only the original entry and adds exactly one Undo step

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

#### Scenario: Page without flashing the palette
- **WHEN** the user pages from Sunday 27 December 2026 to Monday 28 December in compact Local view
- **THEN** the chooser changes from Sun 27 to Mon 28 with the full date accessible
- **AND** the palette remains visible in position while the next day loads without showing yesterday’s bookings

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

### Requirement: Share header space and keep controls accessible

At default display and text settings in Pixel 6 Pro portrait, the working timeline SHALL use exactly two header rows in both Local and Server.
The first row SHALL contain Previous, the date picker button, Next, a calendar icon for Today, the source-specific actions, the source selector and overflow in that order.
The selector SHALL show the current source as a single tappable phone or cloud icon on the 411 dp Pixel and both segments when space permits.
Local SHALL show adjacent Undo and Redo icons and Server SHALL centre Refresh in the same space, keeping the selector and overflow fixed.
The second row SHALL dedicate approximately three quarters of its width to minus, the zoom slider, plus and the percentage reset, with compact two-line status in the remaining quarter.
Contextual editing and save recovery controls SHALL temporarily replace the second row when needed and restore zoom and status when resolved.
Today, zoom and the applicable history or refresh actions SHALL remain directly accessible without opening a menu whenever available.
Controls SHALL have accessible names and distinct touch targets of at least 48 dp in each dimension.
Header icons SHALL have matching long-press tooltips.
On narrower displays or with enlarged text, controls SHALL wrap as needed without clipping or overlap.

#### Scenario: Operate the compact header

- **WHEN** the user moves the second-row slider between its limits and taps the first-row date at standard Pixel portrait size
- **THEN** the selected day has not changed and the picker shows the complete date
- **AND** tapping the percentage after dismissing the picker restores 100%

#### Scenario: Use large text

- **WHEN** a narrow viewport or enlarged font leaves insufficient room for the combined controls
- **THEN** the user can still page, choose a date, return to Today, adjust zoom, reset and invoke available Undo and Redo steps with TalkBack
- **AND** the source selector, overflow and Server refresh action remain accessible on the working timeline

#### Scenario: Find both history controls

- **WHEN** the user visits the Local or debug sample header with no history
- **THEN** adjacent standard Undo and Redo icons are visible, disabled and labelled for accessibility
- **AND** after one successful creation only Undo is enabled and after undoing it only Redo is enabled

#### Scenario: Keep the grid aligned when switching sources

- **WHEN** the user switches from Local to Server and back at standard Pixel portrait size
- **THEN** Refresh replaces both history icons in Server and the history icons return in Local
- **AND** the source selector, overflow and top of the time grid stay in the same positions

### Requirement: Select tightly spaced times precisely

The grid SHALL retain true time boundaries at all scales and offer labelled selection without precision dragging.
When a tap could target several compressed entries or empty slots, the app SHALL offer individually selectable candidates in time order with full times and project codes in working mode and sample labels in sample mode for occupied intervals.
Dismissing the chooser SHALL leave the day unchanged.
Hour labels SHALL remain legible without overlapping and the right-hand palette SHALL scroll independently of the grid.

#### Scenario: Choose a short entry at 25%
- **WHEN** a tap covers a free 10:00 quarter-hour, Admin at 10:15 and Beta starting at 10:30
- **THEN** selecting Admin opens its editor and selecting 10:00 instead selects only the empty quarter-hour
- **AND** neither action commits an edit or consumes Undo

### Requirement: Adjust allocation endpoints in the editor

The editor SHALL provide a two-handle slider with live start, end and duration and independent labelled quarter-hour controls for both endpoints usable with TalkBack.
The lower limit SHALL be the latest end at or before the original start or, if absent, two hours before the original start.
The upper limit SHALL be the earliest start at or after the original end or, if absent, two hours after the original end.
Limits SHALL remain fixed during the edit and clamp to 05:00–24:00.
Each endpoint SHALL snap to 15 minutes, leave at least 15 minutes between endpoints and allow touching a neighbour without modifying it.
The editor SHALL retain the draft across activity recreation and recheck conflicts on save.

#### Scenario: Correct several fields together
- **WHEN** the user opens 10:00–11:00 between 09:30 and 12:00, adjusts it to 09:45–11:30 and changes the note and project
- **THEN** the slider still spans 09:30–12:00 and reports 1h 45m before saving
- **AND** saving changes only this entry and one Undo restores all four original fields

#### Scenario: Apply each fallback independently
- **WHEN** the user opens 10:00–11:00 without neighbours
- **THEN** the limits are 08:00 and 13:00
- **AND** with only a previous end at 09:30 they are 09:30 and 13:00
- **AND** with only a next start at 12:00 they are 08:00 and 12:00

#### Scenario: Respect day boundaries and prevent crossing
- **WHEN** an isolated 05:15–23:45 entry is opened
- **THEN** the outer limits are 05:00 and 24:00 and both endpoints can reach them
- **AND** moving either endpoint towards the other stops one quarter-hour away

#### Scenario: Keep fixed times accessible
- **WHEN** the user opens 10:15–10:30 between touching neighbours
- **THEN** both times and the 15-minute duration are announced, time adjustment is unavailable and the project and notes remain editable

#### Scenario: Use exact controls and preserve a draft
- **WHEN** the user moves the start earlier by one quarter-hour using TalkBack and recreates the activity
- **THEN** the original limits, adjusted start and unchanged end remain in the draft with the updated duration

#### Scenario: Detect a new conflict
- **WHEN** another committed edit occupies part of a proposed extension before Save
- **THEN** the app explains the conflict, preserves the newer work and offers a refreshed view without applying any draft field

#### Scenario: Edit inside an existing clash

- **WHEN** a 10:00–11:00 booking overlaps 09:00–10:30
- **THEN** the original 10:00 start remains available and a change to 10:15 can be saved
- **AND** changing the start to 09:45 cannot be committed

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

### Requirement: Resolve project eligibility explicitly

Changing project SHALL retain eligible tags, refresh suggestions and identify incompatible tags without silently removing or transferring them.
The editor SHALL prevent Save until incompatible links are removed or the user returns to a compatible project.
An activity with an unresolved legacy client SHALL remain editable without tickets.

#### Scenario: Switch clients without losing the draft
- **WHEN** the user switches a tagged TDA1 draft to TDA2 and then to BA-CP-EINVFR
- **THEN** TDA2 retains the links and the ECP selection flags them and blocks Save
- **AND** returning to DSP restores eligibility or explicitly removing the incompatible tags permits an untagged ECP save

#### Scenario: Maintain historical entries
- **WHEN** the user opens a legacy activity whose project has no client
- **THEN** the editor explains how to enable tickets and allows time and note corrections
- **AND** after a client is assigned, ticket editing works even if the original project is inactive

### Requirement: Keep ticket labels accessible

Cards SHALL show numbers where space permits without obscuring existing information or changing interval geometry.
The editor and accessibility description SHALL expose all selected numbers even on compressed cards.
Each chip SHALL have separately labelled detail and removal actions.

#### Scenario: Inspect a short tagged activity
- **WHEN** a 15-minute activity has three tags at 25% zoom
- **THEN** the accessible entry lists all three and the editor exposes them without clipping at enlarged text sizes
- **AND** the user can reach Save, Delete and Cancel with the keyboard open

### Requirement: Identify the installed Android build

The timeline SHALL offer an accessible About action showing the installed version name, version code, build type, local update time and a short base APK identifier offline.
The dialog SHALL be dismissible without changing the day, pending selection or activity history.

#### Scenario: Identify a trial build
- **WHEN** the user opens About on a debug build
- **THEN** the dialog shows the app version and debug variant and the identifier matches the first 12 hexadecimal digits of the base APK SHA-256
- **AND** closing it returns to the previous timeline state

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

### Requirement: Place concurrent bookings in stable lanes

Both sources SHALL group timed activities by connected positive intersections on the complete date.
Each activity SHALL retain its lane and true time span throughout the group, independent of zoom, scrolling and input order.
The main lane SHALL take compatible ANDROID bookings first, then other origins, with earlier start and then ascending UUID breaking ties within each tier.
Remaining activities SHALL reuse the first free secondary lane in start and UUID order.
Isolated activities SHALL occupy full width.
Local SHALL retain the project palette and render secondary activities as narrow project-coloured bars alongside the main card.

#### Scenario: Prefer capture origin after correction

- **WHEN** WEB spans 09:00–10:30 and an ANDROID booking corrected on the web spans 10:00–11:00
- **THEN** the Android booking occupies the main lane and the WEB bar spans the entire 90 minutes
- **AND** reloading in reverse order or zooming into 09:30 preserves both lanes

#### Scenario: Reuse a secondary lane

- **WHEN** an ANDROID booking contains two touching shorter WEB bookings followed by an isolated IMPORT booking starting at the Android end
- **THEN** the shorter bookings share one secondary lane and the isolated booking is full width

#### Scenario: Distinguish three simultaneous bookings

- **WHEN** two ANDROID bookings and one WEB booking have identical times
- **THEN** the lower Android UUID takes the main lane and both other activities remain separately visible
- **AND** an earlier Android start takes priority over UUID when the starts differ

### Requirement: Reach each affected activity

Local SHALL mark overlaps with a non-colour visual and spoken indication distinct from pending work.
Selection SHALL provide at least 48 dp touch targets and offer an accessible chooser when several targets match.
An accessible list SHALL expose every affected booking even at minimum zoom.
The app SHALL open the chosen editable UUID in the existing editor and preserve all other bookings.

#### Scenario: Resolve an ambiguous touch

- **WHEN** a tap near a narrow bar could select two bookings with the same project and times
- **THEN** the chooser gives each a distinguishable label with full times, project code and origin
- **AND** TalkBack can select the secondary activity without starting a drag or opening the main activity
- **AND** dismissing the chooser changes neither work nor history

### Requirement: Scroll during time edits
The timeline SHALL scroll toward the upper or lower grid edge while the user holds an active move, resize or shared boundary drag just inside that edge.
The preview SHALL track actual scroll distance and preserve existing snapping and validation.

#### Scenario: Extend beyond the viewport
- **WHEN** the user holds the end handle near the bottom edge while dragging
- **THEN** later times appear continuously until the day ends or the finger leaves the edge
- **AND** release stops scrolling and commits only a valid preview as one edit

#### Scenario: Move earlier and cancel
- **WHEN** the user drags a booking near the top edge then cancels
- **THEN** earlier times appear up to the start of the grid and cancellation stops scrolling without saving
