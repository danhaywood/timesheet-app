## MODIFIED Requirements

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

## ADDED Requirements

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
