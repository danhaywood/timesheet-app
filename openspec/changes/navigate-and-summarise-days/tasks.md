## 1. Calculate daily totals

- [ ] 1.1 Implement a pure Kotlin summary of committed wall-clock minutes grouped by project UUID in catalogue order.
- [ ] 1.2 Calculate Recorded and Work using the original Domestic UUID and format compact and spoken durations.
- [ ] 1.3 Unit test empty days, gaps, repeated projects, adjacent intervals, 23:45–24:00, Domestic-only days and the sum of project rows.
- [ ] 1.4 Test inactive projects, renamed projects, reuse of the Domestic name and changes of colour or alias.

## 2. Add the working timeline summary

- [ ] 2.1 Bind the summary to the current date, committed entries and full catalogue, including changes within the same TimelineDay.
- [ ] 2.2 Add an accessible recorded duration to the idle status area alongside Projects while preserving the device-only message and editing controls.
- [ ] 2.3 Build the scrollable read-only breakdown with the selected date, both totals, labelled project rows, empty state and Close action.
- [ ] 2.4 Hide unavailable results during date changes and errors, keep recovery actions accessible and refresh or dismiss an open breakdown when its source changes.

## 3. Verify offline behaviour

- [ ] 3.1 Test creation, resize, reassignment, shared boundaries, deletion and Undo against the displayed figures, including drafts, failed writes, retry and discard.
- [ ] 3.2 Exercise all four date controls, late results, failed reads, empty dates, recreation and return to a saved date after offline restart.
- [ ] 3.3 Verify large text, TalkBack, long project lists and dismissal with both palette layouts while preserving zoom, visible time and Undo.
- [ ] 3.4 Run the Android build, unit and isolated emulator tests and repeat the Alpha, Beta and Domestic demonstration in airplane mode.
