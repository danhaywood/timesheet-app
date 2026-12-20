## 1. Multi-step Undo and storage

- [x] 1.1 Replace the single previous list with ordered session history and test four successive reversals, editing after Undo, no-ops and shared boundaries.
- [x] 1.2 Push or consume exactly one step on verified commit and test rollback, failed reads, Retry, Discard, duplicate taps and lost acknowledgements.
- [x] 1.3 Rebind every snapshot by project UUID after catalogue changes and test renamed and inactive projects, Totals, recreation, date switches, restart and stale day refresh.

## 2. Allocation editor

- [x] 2.1 Implement and unit test fixed bounds, independent two-hour fallbacks, quarter-hour snapping, day limits, touching neighbours and minimum duration.
- [x] 2.2 Add the two-handle slider, live time and duration summary and labelled earlier and later controls with disabled limits and a fixed-slot state.
- [x] 2.3 Retain the complete draft through recreation, validate against current neighbours and save times, project and description together while preserving the allocation UUID.
- [x] 2.4 Replace delete confirmation with a single submission against the saved entry, announce success and expose Undo after commit.
- [x] 2.5 Test cancellation, stale neighbours, failed Save and Delete, retry and restoration of the original details after deleting with unsaved changes.
- [x] 2.6 Widen the activity editor and verify each ECP chip fits on one line when selected and unselected on the Pixel, with full-width rows and readable large-text fallback.

## 3. Timeline controls and touch

- [x] 3.1 Apply 25%–150% bounds to pinch, slider and buttons with 25-point stops, 100% reset and tests for fractional anchors and a fully visible day.
- [x] 3.2 Combine the date pager and zoom group on the standard Pixel portrait layout, preserving Today, reset, date picker, sample mode and accessible wrapping.
- [x] 3.3 Preserve accurate card geometry, avoid overlapping hour labels and provide the time-ordered chooser for ambiguous taps on compressed entries and gaps.
- [x] 3.4 Test both palettes, adjacent quarter-hours, scroll and drag interruption, range selection and day navigation at minimum and maximum zoom.

## 4. Device and accessibility checks

- [x] 4.1 Update the Android verification guide and Compose tests for the new zoom stops, direct deletion and repeated Undo.
- [x] 4.2 Check the compact row, large text, TalkBack labels, keyboard access, handle reach and edge scrolling on the reference emulator and prepare the equivalent Pixel trial.
- [x] 4.3 Verify the four-step reversal and combined editor save on a disposable database, including monthly totals and the persisted result after restart.
