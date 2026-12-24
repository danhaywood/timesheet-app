## MODIFIED Requirements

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
