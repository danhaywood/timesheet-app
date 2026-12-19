## 1. Prepare the sample day and time axis

- [x] 1.1 Define the fixed date, six sample projects and eight allocations in the design. Add JVM checks for valid project references, quarter-hour alignment, chronological order and the two example gaps.
- [x] 1.2 Implement shared time-to-position calculations. Test the first and last boundaries, proportional block heights, adjacent edges at fractional density and scale changes with end-of-day clamping.

## 2. Build the read-only screen

- [x] 2.1 Compose the sample date header, fixed right-hand palette and vertically scrolling time labels and grid with hour and quarter-hour marks.
- [x] 2.2 Position individually labelled allocation cards on the grid. Expose complete semantics per entry and verify that the short Admin entry and adjacent blank interval each occupy one slot.
- [x] 2.3 Add Overview and Detail controls. Exercise both directions of scale change, preservation of the top interval and scrolling to 18:00 with a stationary palette in Compose tests.

## 3. Integrate and evaluate

- [x] 3.1 Replace the greeting in MainActivity and its preview. Update the activity test to assert the displayed sample date and meeting independently of the palette. Retain the package check.
- [x] 3.2 Update the emulator guide's launch, screenshot, report and failure diagnosis instructions. Verify a deliberately mismatched meeting expectation fails, then restore the correct assertion.
- [x] 3.3 Run the debug build, unit and connected tests. On the Medium Phone API 37 emulator verify offline launch, capture the same morning at both scales, check contrast in both themes and inspect the final interval.
- [x] 3.4 Record the visible hours, Admin block height, label clipping and gap visibility for both scales in the guide. Recommend a starting scale for the next editing experiment and record any remaining limitations.
