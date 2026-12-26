## 1. Repeatable data and day calculations

- [ ] 1.1 Provide the disposable DSP and ECP fixture for 24d.2b MT-6 with fixed UUIDs, origins, expected totals and reset instructions.
- [ ] 1.2 Implement deterministic group and lane assignment in web common Kotlin and test adjacency, equal starts, nesting, chained intersections, varying input order and end of day.
- [ ] 1.3 Derive exact affected spans and booked, distinct and excess seconds and test duration-only, excluded, cross-client and three-way cases against DayReport expectations.

## 2. Connected weekly editor

- [ ] 2.1 Render timed lanes with aligned headers and compact markers for dense or short entries while preserving the standalone preview and duration-only view.
- [ ] 2.2 Extend the Activities list and details with origin, identity, accessible labels, keyboard activation and focus recovery after edit or deletion.
- [ ] 2.3 Show provisional day figures, affected intervals and separate allocation warnings and test refresh, navigation, owner changes and unchanged project totals.

## 3. Correcting saved work

- [ ] 3.1 Check proposed pairwise intersections for creation and correction and retain invalid drafts with the affected times and identities.
- [ ] 3.2 Verify notes-only saves, staged reductions, deletion and rejection of transferred clashes while preserving UUIDs, origins, precise increments and links.
- [ ] 3.3 Exercise unique and ambiguous boundaries, both halves of an atomic move, stale conflicts and lost-reply retries through the existing Save path.

## 4. Reporting and browser acceptance

- [ ] 4.1 Verify DayReport preview and finalisation on current persisted data before and after correction, including unaffected work and the outstanding DSP ticket until allocated.
- [ ] 4.2 Run web JVM tests, WasmJS browser builds and backend verification with the bundled editor.
- [ ] 4.3 Check the connected browser with keyboard and pointer at normal and enlarged text sizes for Dan, Andi and Seb and verify both corrected bookings after reload.
- [ ] 4.4 Document the web rehearsal, expected reporting results and fixture handoff for 24d.2b with activity uploads still disabled.
