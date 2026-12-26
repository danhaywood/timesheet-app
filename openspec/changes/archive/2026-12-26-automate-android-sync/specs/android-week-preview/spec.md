## MODIFIED Requirements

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
