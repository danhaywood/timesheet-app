## MODIFIED Requirements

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
The screen SHALL keep a right-hand palette of six named projects with distinct colours visible as the timeline scrolls.
Each allocation SHALL show its project name and matching colour and expose a separate semantics node with the project, start, end and any description.

#### Scenario: Identify work while scrolling
- **WHEN** the user scrolls from the morning meeting to the afternoon
- **THEN** Alpha, Beta, Gamma, Delta, Admin and Domestic remain in the same palette positions
- **AND** both Alpha entries use the same project name and colour as the palette

#### Scenario: Inspect a short allocation without relying on colour
- **WHEN** the Admin allocation is visible at any zoom level
- **THEN** its project name is legible inside its own interval
- **AND** a Compose test can identify the entry independently of the palette by Admin, 10:15, 10:30 and Email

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

### Requirement: Keep edits during the session
The timeline SHALL maintain a single in-memory set of allocations across scrolling and scale changes and identify the temporary sample data to the user.

#### Scenario: Review an edit at another scale
- **WHEN** the user adds Alpha at 12:15, zooms from 100% to 175% and scrolls away and back
- **THEN** the same entry appears exactly once at the same time

#### Scenario: Start a fresh session
- **WHEN** the app process is restarted after editing
- **THEN** the original eight entries appear on the sample day
