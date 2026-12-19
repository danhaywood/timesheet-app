# Daily timeline

## Purpose

Show a sample working day so users can distinguish work, breaks and short allocations at two scales.
## Requirements
### Requirement: Display a scrollable sample day
The app SHALL open offline on a labelled sample day with a vertical quarter-hour grid, distinct hour marks and a single lane of editable allocations.

#### Scenario: Launch without connectivity
- **WHEN** the user opens the app in airplane mode
- **THEN** the screen identifies Friday 18 December 2026 as sample data and initially shows the morning from 06:00
- **AND** each hour contains four equally spaced quarter-hour intervals

#### Scenario: Inspect the end of the day
- **WHEN** the user scrolls to the bottom of a freshly opened sample day
- **THEN** the 24:00 boundary is visible and the time after the last sample entry at 17:45 is empty
- **AND** scrolling back reveals the same morning allocations without changes

### Requirement: Preserve time placement and gaps
The timeline SHALL align each allocation with its start and end boundaries and leave unallocated intervals empty at both scales.

#### Scenario: Compare a meeting, a break and a short entry
- **WHEN** the morning of the unedited sample day is visible
- **THEN** the Alpha architecture meeting occupies four intervals from 09:00 to 10:00
- **AND** the interval from 10:00 to 10:15 contains no allocation
- **AND** Admin occupies exactly 10:15 to 10:30 and meets Beta at 10:30 without a gap or overlap

#### Scenario: Distinguish an explicit domestic activity from a break
- **WHEN** the user views midday on the unedited sample day
- **THEN** the grid remains empty from 12:15 to 12:30 and shows Domestic from 12:30 to 13:00

### Requirement: Identify projects and allocations
The screen SHALL keep a right-hand palette of six named projects with distinct colours visible as the timeline scrolls. Each allocation SHALL show its project name and matching colour and expose a separate semantics node with the project, start, end and any description.

#### Scenario: Identify work while scrolling
- **WHEN** the user scrolls from the morning meeting to the afternoon
- **THEN** Alpha, Beta, Gamma, Delta, Admin and Domestic remain in the same palette positions
- **AND** both Alpha entries use the same project name and colour as the palette

#### Scenario: Inspect a short allocation without relying on colour
- **WHEN** the Admin allocation is visible in either scale
- **THEN** its project name is legible inside its own interval
- **AND** a Compose test can identify the entry independently of the palette by Admin, 10:15, 10:30 and Email

### Requirement: Compare timeline scales
The user SHALL be able to switch between an initial compact Overview and a taller Detail scale without modifying sample data.

#### Scenario: Compare the same morning
- **WHEN** the user switches from Overview to Detail on initial launch
- **THEN** each quarter-hour occupies more vertical space and the timeline still begins at 06:00
- **AND** switching back restores the compact spacing and the same allocation boundaries

#### Scenario: Change scale after scrolling
- **WHEN** the user changes scale partway through the day
- **THEN** the same quarter-hour remains at the top of the viewport unless the end of the day limits scrolling
- **AND** in that case the view stops at the end of the day

### Requirement: Distinguish core hours
The timeline SHALL lightly shade 05:00–06:00 and 19:00–24:00 in both scales while keeping all 76 quarter-hours equally editable.

#### Scenario: Work across a core boundary
- **WHEN** the user scrolls up from 06:00, drops Alpha at 05:00 and extends it to 06:15
- **THEN** one allocation spans the shaded and unshaded intervals

#### Scenario: Inspect the evening
- **WHEN** the user scrolls to 19:00
- **THEN** the shading begins at 19:00 and continues to midnight

### Requirement: Create an allocation from the palette
The user SHALL be able to drag any palette project into a free visible quarter-hour in either scale to create exactly one 15-minute allocation with an empty description.

#### Scenario: Drop inside a gap after scrolling
- **WHEN** the user scrolls Detail to midday and drops Alpha inside the gap between 12:15 and 12:30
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
- **WHEN** the user swipes up immediately over a visible card in Detail
- **THEN** later times come into view without opening an editor or changing any entry

#### Scenario: Move across occupied time to a free slot
- **WHEN** the user holds Admin at 10:15–10:30 in Overview and drags it past Beta to 12:15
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
Creation, moves and resizes SHALL preview the candidate times before release and commit only valid placements on release.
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
The timeline SHALL maintain a single in-memory set of allocations across scrolling and scale changes and identify the temporary sample data to the user.

#### Scenario: Review an edit at another scale
- **WHEN** the user adds Alpha at 12:15, switches scales and scrolls away and back
- **THEN** the same entry appears exactly once at the same time

#### Scenario: Start a fresh session
- **WHEN** the app process is restarted after editing
- **THEN** the original eight entries appear on the sample day
