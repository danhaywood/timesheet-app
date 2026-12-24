## 1. Shared day layout

- [ ] 1.1 Project both Android sources into one interval model keyed by UUID with exact recorded times and immutable creation origin, including early work.
- [ ] 1.2 Implement group detection, Android priority and deterministic lane reuse with unit tests for shuffled input, adjacency, partial, nested, chained, identical and three-way intersections.
- [ ] 1.3 Test stable lane geometry across viewport changes and a fresh download after web correction, including two competing Android bookings and an isolated import.

## 2. Safe local correction

- [ ] 2.1 Separate individual record validation from pairwise transition checks and test incremental reductions, notes, deletion, unchanged intersections and transfers onto a third activity.
- [ ] 2.2 Accept valid concurrent records on Room reload and validate proposed writes against the full current day, testing protected early work, origin, ticket links, stale drafts and transactional rollback.
- [ ] 2.3 Apply the transition checks to creation, movement, resizing and both sides of shared boundaries, disambiguating touching neighbours and testing cancellation.
- [ ] 2.4 Derive free slots, range validity, bounded gaps and editor limits from all intervals and verify that intersecting neighbours leave the original draft selectable.
- [ ] 2.5 Exercise exact Undo and Redo with overlapping snapshots, checking history invalidation, pending-operation reversal and restart after a partial correction.

## 3. Local and Server presentation

- [ ] 3.1 Render the Local main card and narrow project-coloured bars at true times without changing palette geometry or ordinary full-width days.
- [ ] 3.2 Add accessible overlap indications and a list of affected activities independent of delivery state, verifying that warnings follow corrections and history.
- [ ] 3.3 Extend hit testing and the compressed-time chooser for adjacent lanes, identical labels and 48 dp targets, verifying secondary UUID selection and gesture cancellation.
- [ ] 3.4 Render equal-width Server lanes and read-only detail selection, preserving early work inspection, source isolation and shared date, zoom and scroll.

## 4. Android acceptance

- [ ] 4.1 Add Compose coverage on a phone-width viewport at low zoom and enlarged text for ambiguous selection, accessible actions, progressive correction, warning clearance and source switching.
- [ ] 4.2 Verify the debug build, JVM tests and emulator suite with disposable overlapping Local and Server fixtures, including a TalkBack walkthrough and regression checks for days without clashes.
