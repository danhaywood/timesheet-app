## 1. Time and zoom calculations

- [x] 1.1 Generalise TimeAxis to map fractional slot positions through rounded boundaries with a shared minimum height for text.
- [x] 1.2 Implement continuous zoom limits, directional button stops, anchored scroll and reset.
- [x] 1.3 Unit test intermediate factors, fractional densities, repeated pinch reversals, half-slot anchors and clamping at 05:00 and 24:00.

## 2. Compose interaction

- [x] 2.1 Replace the mode selector with a slider between labelled minus and plus controls with percentage/reset beside the date and start at 100% from 06:00.
- [x] 2.2 Update grid layout, shading, cards, hit testing and preview coordinates from the same zoom and scroll state while keeping the palette and header fixed.
- [x] 2.3 Integrate two-finger zoom and time-axis double-tap with scrolling and editing, cancelling interrupted previews and suppressing stray taps.
- [x] 2.4 Adapt existing Compose checks and test button limits, reset, moving pinch centres, edits after zoom and interrupted gestures including palette drops.
- [x] 2.5 Check that the 10:00 gap, Admin label and adjacent Beta boundary stay distinct at minimum, intermediate and maximum zoom and that invalid edits still fail.

## 3. Device verification

- [x] 3.1 Update the emulator guide to reproduce the same morning at 50% and 150% and distinguish historical observations from current instructions.
- [x] 3.2 Run the debug build and unit tests, then run connected tests on the intended API 37 emulator.
  With the Pixel also connected, both debug APKs were installed only on emulator-5554 and AndroidJUnitRunner ran all 14 tests there via serial-specific ADB.
  All 10 unit tests and 14 emulator tests passed.
- [x] 3.3 Inspect fresh morning screenshots at both comparison levels and record visible hours, short-card legibility, gaps and palette alignment.
- [x] 3.4 On the Pixel 6, try pinching around 11:00, resetting, and dropping Alpha at 12:15 with one hand, recording any drift, mis-taps or accidental edits for Activity 4.
  On 20 December the user reported that zoom worked nicely on the Pixel 6 Pro and requested archive.
  Individual gesture results and one-handed mis-tap counts were not reported.
  Carry the one-handed comparison into Activity 4.
