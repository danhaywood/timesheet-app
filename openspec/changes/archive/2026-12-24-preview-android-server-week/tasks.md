## 1. Reuse the validated mobile read

- [x] 1.1 Extract the shared authenticated weekly read and decoded Android mapping while retaining the existing connection check and offline fixture tests.
- [x] 1.2 Read the selected local Monday with the verified origin and owner, enforcing stored owner agreement and testing invalid, partial and empty responses.
- [x] 1.3 Build isolated activity details from downloaded projects and ticket numbers, including unscheduled work and the final quarter-hour.

## 2. Manage the preview lifecycle

- [x] 2.1 Add source selection and one in-memory week keyed by origin, owner and Monday with fetch time, explicit refresh and retry.
- [x] 2.2 Cancel obsolete work, reject stale callbacks and invalidate preview data on disconnect, denial or binding changes.
- [x] 2.3 Test request counts across toggles, rotation, week boundaries, failed refresh, delayed replies and offline return to Local.

## 3. Share navigation and display read-only work

- [x] 3.1 Keep one selected date, zoom and scroll position across sources and loading states while preserving same-day local history and the existing date-change rules.
- [x] 3.2 Add the compact Local / Server segmented control, accessible selected state, responsive status row, pending count and edit guards with no change to the debug sample.
- [x] 3.3 Present missing connection guidance, loading, owner, fetch time, Refresh, empty days, actionable errors and Retry with Local always available during reads.
- [x] 3.4 Reuse the grid with inspection-only interactions, accessible activity details, disambiguation and a list for work outside the grid.

## 4. Verify comparison and local isolation

- [x] 4.1 Add Compose tests for shared navigation, repeated switching, restoration, zoom limits, large fonts, read-only gestures and local save recovery.
- [x] 4.2 Use a populated Room test store to verify unchanged bookings, catalogue, totals, references, pending payloads and same-day Undo and Redo across preview outcomes.
- [x] 4.3 Run the Android debug build, unit tests and emulator suite using the documented device selection procedure.
- [x] 4.4 Document a Pixel rehearsal in manual-tests.md covering a known server booking, repeated comparison, web changes followed by Refresh, offline return and disconnect, distinguishing verified results from untested expectations.

## 5. Compact the working header after the first Pixel rehearsal

- [x] 5.1 Arrange date navigation, calendar Today, history or centred Refresh, the fixed phone / cloud switch (one current-source button on the Pixel and two segments where space permits) and overflow in row one, with zoom and status sharing row two approximately 75/25.
- [x] 5.2 Add source-specific overflow actions, direct Connection and About access, compact status with tappable details and second-row contextual controls while preserving edit and recovery guards.
- [x] 5.3 Add accessible icon names, tooltips, selected-state cues, 48 dp targets and responsive wrapping, update affected Compose tests and rerun the Android build, unit and emulator suites for layout, menus, editing, switching and viewport retention.
- [x] 5.4 Update manual-tests.md and repeat the Pixel rehearsal in both sources, checking two-row alignment, off-grid access, status details, enlarged text, editing and unchanged pending work.
