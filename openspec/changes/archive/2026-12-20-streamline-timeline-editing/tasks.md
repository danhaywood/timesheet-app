## 1. Day operations and undo

- [x] 1.1 Add pure range and bounded-gap calculations with unit tests for reversed endpoints, crossed allocations, open ends and 23:45–24:00.
- [x] 1.2 Validate and commit a candidate day in one operation, preserving sorted entries and stable identities for paired edits.
- [x] 1.3 Test both directions of boundary movement, minimum duration, non-touching entries, stale neighbours and rejection without a partial update.
- [x] 1.4 Route saves and deletions through the same one-step undo history and test every edit kind, history replacement, no-ops and cancellation.

## 2. Touch interactions

- [x] 2.1 Add tap selection, time and duration preview, Cancel, Back and explicit Fill gap to the existing grid with accessible labels.
- [x] 2.2 Support project taps to commit the range and retain the single-slot palette drag, card editor, vertical scrolling and anchored zoom.
- [x] 2.3 Add a shared handle for touching entries with paired previews, cancellation and separate single-entry handles.
- [x] 2.4 Expose Undo and clear stale previews and handles after restoration while retaining the view settings.
- [x] 2.5 Add a session-only palette position switch, measure the actual grid bounds and support bottom-palette scrolling and upward drag.

## 3. Verification and comparison

- [x] 3.1 Exercise range entry and gap filling in Compose at 50%, intermediate zoom and 300%, including cancellation and a selection spanning a scroll.
- [x] 3.2 Verify the shared handle and independent handles, second-finger interruption, undo and preservation of both breaks.
- [x] 3.3 Test both layouts for tap and drag entry, fixed project labels, pinch and slider anchoring, and initial meeting visibility.
- [x] 3.4 Update the emulator guide, run Android build, unit and emulator checks and inspect fresh screenshots of both layouts.
- [ ] 3.5 Run the matched phone trials in the design and record time, mis-taps, accidental changes and the preferred interaction and palette.
  The user reported that Activity 4 worked nicely on the Pixel 6 Pro and approved archiving on 20 December 2026 without the measurements.
  No timings, error counts or palette preference were reported.
