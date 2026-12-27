## 1. Display order and local storage

- [ ] 1.1 Add a shared Android display comparator with tests for favourite groups, full codes, mixed case, punctuation, filtering and unchanged source order.
- [ ] 1.2 Persist local project UUID favourites atomically in private installation storage and test empty state, concurrent changes, restart, failed writes and retry.
- [ ] 1.3 Expose preferences through working screen state independently of Room day snapshots and isolate the debug sample.

## 2. Project management and timeline

- [ ] 2.1 Add an accessible star toggle to saved project rows and preserve row editing, search, Needs client filtering and the inactive section.
- [ ] 2.2 Apply the shared order to the working palette, activity picker, active Projects results and client details, preserving inactive booking correction and catalogue positions.
- [ ] 2.3 Mark favourites on palette tiles and reveal the reordered top after a change while preserving gesture targets, grid viewport, selection and history.

## 3. Regression and acceptance checks

- [ ] 3.1 Test creation, retirement, reactivation, incoming position changes and deletion followed by replacement, including preservation of local IDs and isolation of new identities.
- [ ] 3.2 Verify toggles with an existing pending edit and scheduled deadline, then sync twice and confirm unchanged command payloads and no preference uploads.
- [ ] 3.3 Exercise offline restart, rotation, filtered lists, accessibility, enlarged text, long ECP codes, assignment, drag, double tap, Undo and Redo on an emulator at Pixel width.
- [ ] 3.4 Check a fresh installation with no stars and the original six-project sample, then run the Android build, unit tests and targeted-device instrumentation suite.
