## 1. Time and zoom calculations

- [ ] 1.1 Generalise TimeAxis to map fractional slot positions through rounded boundaries with a shared minimum height for text.
- [ ] 1.2 Implement continuous zoom limits, directional button stops, anchored scroll and reset.
- [ ] 1.3 Unit test intermediate factors, fractional densities, repeated pinch reversals, half-slot anchors and clamping at 05:00 and 24:00.

## 2. Compose interaction

- [ ] 2.1 Replace the mode selector with labelled minus, percentage/reset and plus controls and start at 100% from 06:00.
- [ ] 2.2 Update grid layout, shading, cards, hit testing and preview coordinates from the same zoom and scroll state while keeping the palette and header fixed.
- [ ] 2.3 Integrate two-finger zoom and time-axis double-tap with scrolling and editing, cancelling interrupted previews and suppressing stray taps.
- [ ] 2.4 Adapt existing Compose checks and test button limits, reset, moving pinch centres, edits after zoom and interrupted gestures including palette drops.
- [ ] 2.5 Check that the 10:00 gap, Admin label and adjacent Beta boundary stay distinct at minimum, intermediate and maximum zoom and that invalid edits still fail.

## 3. Device verification

- [ ] 3.1 Update the emulator guide to reproduce the same morning at 50% and 150% and distinguish historical observations from current instructions.
- [ ] 3.2 Run the debug build and unit tests, then run connected tests with only the intended API 37 emulator connected.
- [ ] 3.3 Inspect fresh morning screenshots at both comparison levels and record visible hours, short-card legibility, gaps and palette alignment.
- [ ] 3.4 On the Pixel 6, try pinching around 11:00, resetting, and dropping Alpha at 12:15 with one hand, recording any drift, mis-taps or accidental edits for Activity 4.
