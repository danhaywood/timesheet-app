# Android week preview

## Purpose

Compare a read-only server week with local work while preserving the selected date, zoom and scroll position.
## Requirements
### Requirement: Switch sources on the daily timeline

The working timeline SHALL provide a single-choice phone (Local) and cloud (Server) icon control on the right of the first header row with one-tap switching whenever navigation is safe.
It SHALL expose the selected source visually and to accessibility services without relying on colour, preserve usable touch targets and keep the local save state and pending count distinct.
A fresh process with a completed setup or migrated offline store SHALL start on Local today from device storage before any resume-triggered network request.
The debug sample SHALL remain isolated without the selector.

#### Scenario: Switch repeatedly on the Pixel

- **WHEN** Dan switches from Local to Server and back on a connected Pixel 6 Pro in portrait
- **THEN** each change takes one tap without opening a menu
- **AND** at default display and text settings the header occupies exactly two rows in both sources
- **AND** the first row contains Previous, the date picker, Next, calendar Today, Undo and Redo or centred Refresh, the source selector and overflow in that order
- **AND** the selector, overflow and grid top remain in the same positions across sources

#### Scenario: Understand the controls

- **WHEN** Dan inspects either source with TalkBack or long presses a header icon
- **THEN** each icon has an accessible name and matching tooltip
- **AND** on the 411 dp Pixel a single 48 dp button shows the current phone or cloud icon and announces the current source and switch destination
- **AND** when both segments fit, the active segment exposes its selected state with a fill and a non-colour cue
- **AND** controls retain distinct touch targets of at least 48 dp in each dimension and can wrap on narrow screens or with enlarged text

#### Scenario: Inspect compact status

- **WHEN** Dan compares Local and a downloaded Server day
- **THEN** the second row dedicates approximately three quarters of its width to minus, the zoom slider, plus and the percentage reset
- **AND** the remaining quarter shows two lines for Local status and pending count or sync time, or Server Read-only and fetch time
- **AND** tapping status reveals full details including the verified owner and fetch date and time in Server

#### Scenario: Open the appropriate menu

- **WHEN** Dan opens overflow
- **THEN** both sources offer Connection and About and About still leads to Connection
- **AND** only Local offers Projects, Totals and Sync
- **AND** the Server toolbar Refresh updates only the read-only week and leaves the working catalogue and baseline untouched
- **AND** Server offers Off grid with the count when there are activities outside the grid

#### Scenario: Protect an unfinished edit

- **WHEN** Dan has a selected range, active manipulation, open editor, outstanding save or failed write requiring recovery
- **THEN** switching is unavailable until the operation is resolved
- **AND** contextual controls replace the second row when needed without adding another header row at default Pixel settings
- **AND** the existing completion, cancellation or recovery controls remain available and normal zoom and status return on resolution

#### Scenario: Read Local status

- **WHEN** Dan checks Local after a successful exchange with zero pending edits
- **THEN** the compact display shows Synced and the last successful exchange time
- **AND** a zero count alone never implies successful sync
- **WHEN** work remains
- **THEN** the logical pending count accompanies Saved locally, Syncing, Offline, Needs attention or Reconnect as appropriate
- **AND** local save errors and edit recovery take priority over sync progress

#### Scenario: Inspect the dashboard

- **WHEN** Dan taps Local status after restarting
- **THEN** accessible details include local persistence, last successful catalogue and activity exchanges, pending and blocked counts, last known permissions and Sync now
- **AND** Outstanding work, correction history and reporting warnings remain separately inspectable
- **AND** an unused catalogue discrepancy alone does not trigger a persistent warning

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

Server SHALL clearly identify the day as read-only and allow inspection of timed work inside and outside the grid using the downloaded catalogue.
Server SHALL use the same stable lane assignments as Local and divide each group width evenly across its lanes.
It SHALL show details where space permits and expose the overlap, origin and full booking details accessibly regardless of colour or available width.
It SHALL omit the palette, local totals, maintenance, Undo, Redo and every editing gesture or accessibility action.

#### Scenario: Inspect an activity

- **WHEN** Dan selects a short booking at low zoom or a booking ending at midnight
- **THEN** he can inspect its complete project code, start, end, duration, notes and all linked ticket numbers
- **AND** ambiguous taps offer an accessible choice of activities
- **AND** tapping gaps, dragging or long pressing cannot open an editor or alter an entry

#### Scenario: Account for work outside the grid

- **WHEN** the server day contains timed activities outside the grid
- **THEN** a labelled list exposes those activities and their durations without inventing time slots
- **AND** only a validated day with no activities shows an empty-day message

#### Scenario: Compare concurrent work

- **WHEN** the user switches from Local to a downloaded day with three concurrent activities and an isolated fourth
- **THEN** the three lanes have equal width, the fourth uses the full grid and date, zoom and scroll position are preserved
- **AND** the user can inspect each UUID at minimum zoom by touch or TalkBack without writing to local storage, pending work or history

#### Scenario: Inspect a clash across the grid edge

- **WHEN** an early server booking intersects a visible booking after 05:00
- **THEN** the overlap is indicated on the visible day and Off grid retains the early booking with its exact times
- **AND** returning to Local restores its own warnings and editing controls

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
