## 1. Model changes to the sample day

- [ ] 1.1 Introduce stable allocation identifiers and a screen-level in-memory state holder seeded from the eight sample entries.
  Test identity across time edits, deletion and reuse of a slot.
- [ ] 1.2 Implement create, move, resize, details and delete operations with one validator for previews and committed time edits.
  Add JVM tests for adjacency, overlaps, day bounds, minimum duration, chronological ordering and preservation of all entries after rejection.
- [ ] 1.3 Extend the time axis with slot lookup and nearest-boundary snapping.
  Test offsets after scrolling, fractional densities, ties and the first and last visible slots at both scales.

## 2. Enable direct interaction

- [ ] 2.1 Render committed state and wire palette drags to a shared preview with snapped times, conflict feedback and cancellation outside the lane.
  Show that session edits are temporary.
- [ ] 2.2 Separate normal scrolling, tapping and long-press movement.
  Preserve the grab offset and duration, and dismiss transient gestures safely on interruption or scale change.
- [ ] 2.3 Add individually labelled upper and lower handles with distinct hit regions for short cards and a discoverable gesture hint.
- [ ] 2.4 Add project and description editing, save and cancel actions, and confirmed deletion.
  Update labels, colours and semantics from committed values.

## 3. Exercise real gestures and inspect results

- [ ] 3.1 Inject touch input using measured bounds in Compose tests.
  Scroll over a card, drag Alpha to 12:15, reject the conflicting extension, shorten Domestic from the top and extend Alpha to 12:45 from the bottom.
  Assert committed state and displayed semantics at each step.
- [ ] 3.2 Cover movement across occupied time, rejection on an occupied destination, cancellation, editing, deletion and retention across scales.
  Verify a fresh session restores the original day.
- [ ] 3.3 Run the debug build, JVM tests and connected tests on the reference emulator.
  Inspect fresh screenshots of both scales, including a preview and the completed 12:15–12:45 entry, and document the repeatable gesture checks and observed limitations in the emulator guide.
