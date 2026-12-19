## 1. Model changes to the sample day

- [x] 1.1 Introduce stable allocation identifiers and a screen-level in-memory state holder seeded from the eight sample entries.
  Test identity across time edits, deletion and reuse of a slot.
- [x] 1.2 Implement create, move, resize, details and delete operations with one validator for previews and committed time edits.
  Add JVM tests for adjacency, overlaps, day bounds, minimum duration, chronological ordering and preservation of all entries after rejection.
- [x] 1.3 Extend the time axis with slot lookup and nearest-boundary snapping.
  Test offsets after scrolling, fractional densities, ties and the first and last visible slots at both scales.

## 2. Enable direct interaction

- [x] 2.1 Render committed state and wire palette drags to a shared preview with snapped times, conflict feedback and cancellation outside the lane.
  Show that session edits are temporary.
- [x] 2.2 Separate normal scrolling, tapping and long-press movement.
  Preserve the grab offset and duration, and dismiss transient gestures safely on interruption or scale change.
- [x] 2.3 Add individually labelled upper and lower handles with distinct hit regions for short cards and a discoverable gesture hint.
- [x] 2.4 Add project and description editing, save and cancel actions, and confirmed deletion.
  Update labels, colours and semantics from committed values.

## 3. Exercise real gestures and inspect results

- [x] 3.1 Inject touch input using measured bounds in Compose tests.
  Scroll over a card, drag Alpha to 12:15, reject the conflicting extension, shorten Domestic from the top and extend Alpha to 12:45 from the bottom.
  Assert committed state and displayed semantics at each step.
- [x] 3.2 Cover movement across occupied time, rejection on an occupied destination, cancellation, editing, deletion and retention across scales.
  Verify a fresh session restores the original day.
- [x] 3.3 Run the debug build, JVM tests and connected tests on the reference emulator.
  Inspect fresh screenshots of both scales, including a preview and the completed 12:15–12:45 entry, and document the repeatable gesture checks and observed limitations in the emulator guide.

## 4. Extend the editable day

- [x] 4.1 Allow entries from 05:00 through 24:00, open at 06:00 and lightly shade time outside 06:00–19:00 in both scales.
- [x] 4.2 Test both end slots, crossing a core boundary and rejection beyond midnight.
  Inspect the opening position and both shaded periods on the reference emulator.

## 5. Clarify the long press

- [x] 5.1 Highlight the held card and show how to move or resize before dragging begins.
  Test the transition from holding to resizing and inspect a single-slot move on the emulator.
