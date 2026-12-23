## ADDED Requirements

### Requirement: Switch sources on the daily timeline

The working timeline SHALL provide a compact, single-choice Local / Server control in the status area with one-tap switching whenever navigation is safe.
It SHALL expose the selected source visually and to accessibility services without relying on colour, preserve usable touch targets and keep the local save state and pending count distinct.
A fresh process SHALL start on Local today without a network request.
The debug sample SHALL remain isolated without the selector.

#### Scenario: Switch repeatedly on the Pixel

- **WHEN** Dan switches from Local to Server and back on a connected Pixel 6 Pro in portrait
- **THEN** each change takes one tap without opening a menu
- **AND** at default text size the selector shares the status row with the relevant actions
- **AND** enlarged text can wrap without hiding the selected source or reducing touch targets below 48 dp

#### Scenario: Protect an unfinished edit

- **WHEN** Dan has a selected range, active manipulation, open editor, outstanding save or failed write requiring recovery
- **THEN** switching is unavailable until the operation is resolved
- **AND** the existing completion, cancellation or recovery controls remain available

### Requirement: Share the date and visible time

Both sources SHALL share a single selected local date, zoom factor and vertical scroll position through source changes, loading, failure and activity recreation.
Previous, Next, Today, date picking, pinch, slider and zoom reset SHALL work in both sources.
The same time SHALL remain at the top of the grid across a switch wherever the grid limits permit.

#### Scenario: Compare a particular hour

- **WHEN** Dan views Monday 14 December 2026 at 150% with 14:00 at the top and switches to Server and back
- **THEN** both sources show the same date, zoom and visible time
- **AND** the local Undo and Redo history and palette position survive the round trip

#### Scenario: Navigate in Server

- **WHEN** Dan moves to Tuesday in Server, changes zoom to 75%, scrolls to 10:00, rotates and selects Local
- **THEN** Local shows Tuesday at 75% with 10:00 at the top where possible
- **AND** the existing date-change rule for local history applies

### Requirement: Read one verified week on demand

Server SHALL use the saved private connection and approved MyWeek operation for the Monday of the selected date.
It SHALL validate the complete original response against the verified owner, stored identities, requested week and supported increment before presenting any data.
It SHALL keep at most one validated week in memory, show the owner and fetch time and support explicit Refresh.

#### Scenario: Set up a missing connection

- **WHEN** Dan selects Server without a verified binding
- **THEN** the app offers the existing Connection settings and a way back to Local without issuing a preview request

#### Scenario: Reuse a downloaded week

- **WHEN** Dan opens Monday 14 December 2026 in Server, visits Sunday 20 December and repeatedly switches to Local and back
- **THEN** only one preview request is made for Monday 14 December
- **AND** the week remains available in memory if connectivity drops
- **AND** Refresh requests that Monday again and updates the displayed data and timestamp on success

#### Scenario: Cross a week boundary

- **WHEN** Dan steps from Sunday 20 December to Monday 21 December in Server
- **THEN** the app requests Monday 21 December and shows loading in place of the previous week
- **AND** rotation does not duplicate the request and a delayed older response cannot replace the selected week

### Requirement: Inspect server work without editing

Server SHALL clearly identify the day as read-only and allow inspection of scheduled and unscheduled work using the downloaded catalogue.
It SHALL omit the palette, local totals, maintenance, Undo, Redo and every editing gesture or accessibility action.

#### Scenario: Inspect an activity

- **WHEN** Dan selects a short booking at low zoom or a booking ending at midnight
- **THEN** he can inspect its complete project code, start, end, duration, notes and all linked ticket numbers
- **AND** ambiguous taps offer an accessible choice of activities
- **AND** tapping gaps, dragging or long pressing cannot open an editor or alter an entry

#### Scenario: Account for work outside the grid

- **WHEN** the server day contains unscheduled work or scheduled activities outside the grid
- **THEN** a labelled list exposes those activities and their durations without inventing time slots
- **AND** only a validated day with no activities shows an empty-day message

### Requirement: Recover safely and isolate local work

The app SHALL keep Local immediately selectable throughout loading and failure, with no dependency on network completion.
Preview operations SHALL leave local records, catalogue, references, totals and pending edits unchanged and SHALL never upload or acknowledge work.
Disconnect or loss of authorisation SHALL invalidate the in-memory preview and its details.

#### Scenario: Recover from a failed read

- **WHEN** a download or refresh times out, fails TLS, returns 401 or 403, or supplies an incomplete, wrong-owner or incompatible week
- **THEN** the app shows the applicable connection or validation guidance and Retry without presenting old or empty bookings
- **AND** returning to Local preserves the selected date and pending edits

#### Scenario: Ignore a late result

- **WHEN** Dan returns to Local or disconnects before a preview response arrives
- **THEN** the late response cannot change the visible source or populate the preview
- **AND** disconnect clears cached data and requires a verified connection before the next preview
