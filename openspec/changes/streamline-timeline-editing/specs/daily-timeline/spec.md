## MODIFIED Requirements

### Requirement: Identify projects and allocations
The screen SHALL keep a palette of six named projects with distinct colours visible as the timeline scrolls.
A fresh session SHALL use the right-hand palette and offer a bottom position with the same project order, colours, tap and drag actions.
Each allocation SHALL show its project name and matching colour and expose a separate semantics node with the project, start, end and any description.

#### Scenario: Identify work while scrolling
- **WHEN** the user scrolls from the morning meeting to the afternoon
- **THEN** Alpha, Beta, Gamma, Delta, Admin and Domestic remain in the same palette positions
- **AND** both Alpha entries use the same project name and colour as the palette

#### Scenario: Inspect a short allocation without relying on colour
- **WHEN** the Admin allocation is visible at any zoom level
- **THEN** its project name is legible inside its own interval
- **AND** a Compose test can identify the entry independently of the palette by Admin, 10:15, 10:30 and Email

#### Scenario: Switch palette while reviewing an edit
- **WHEN** the user switches to the bottom palette at 125% after adding Alpha at 12:15
- **THEN** the same six projects are reachable below the grid and the zoom and entries are unchanged
- **AND** switching back leaves the previous edit available to undo

#### Scenario: Drag upwards from the bottom
- **WHEN** the user drags Gamma upwards from the bottom palette onto 23:45 on the original day
- **THEN** one Gamma entry occupies 23:45–24:00
- **AND** scrolling the palette alone creates no entry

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

## ADDED Requirements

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
- **AND** restarting the process restores the eight sample entries with Undo unavailable
