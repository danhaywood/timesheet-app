## 1. Session history and local saves

- [x] 1.1 Model new edits, Undo and Redo explicitly in TimelineDay and test multiple reversals, shared boundaries, original IDs, combined edits and deletions in memory.
- [x] 1.2 Test that a committed branch drops only future steps and that cancellation, invalid input and unchanged saves preserve both stacks.
- [x] 1.3 Carry the operation through WorkingTimeline and the guarded Room restore path, testing double taps, rollback, Retry, Discard, failed reads and lost acknowledgements.
- [x] 1.4 Rebind both histories on catalogue changes and verify inactive projects, recreation, date changes, restart and incompatible refreshes.

## 2. Header and palette

- [x] 2.1 Remove the palette switch, bottom layout, placement state and alternate gesture handling in both sample and working modes.
- [x] 2.2 Fill taller right-hand cells with project colours and add contrasting names, accessible actions, press and drag feedback and tests in both themes.
- [x] 2.3 Verify independent scrolling, tap assignment, drag from the last visible project, interrupted gestures, both zoom extremes and empty-catalogue management.
- [x] 2.4 Add adjacent standard Undo and Redo icons with accessible labels and test availability, deletion announcements, compact navigation and large-text wrapping.
- [x] 2.5 Cancel repeated slot and endpoint taps and test range changes, compressed choices and unchanged history.

## 3. Activity editor

- [x] 3.1 Replace the chip list with a labelled drop-down bound to the draft and test catalogue order, selected state, inactive retention and no active replacements.
- [x] 3.2 Check keyboard dismissal, Back, rotation, Cancel, combined Save, Delete with a draft and restoration of times, project and notes through Undo and Redo.
- [x] 3.3 Measure all eight ECP names in the menu and closed field at default Pixel portrait settings and verify wrapping and reachable actions at enlarged text sizes.

## 4. Integration and device checks

- [x] 4.1 Verify monthly project and client totals across Undo and Redo, report navigation, failed writes and offline restart using a disposable database.
- [x] 4.2 Update the Android verification guide and migrate existing device checks from placement buttons, text-only Undo and chip selectors to the new controls.
- [x] 4.3 Exercise the full catalogue and original sample on the emulator and prepare the Pixel trial covering cell spacing, contrast, gesture accuracy, editor space and history branching.
