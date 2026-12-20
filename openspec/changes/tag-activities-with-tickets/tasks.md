## 1. Ticket identity and eligibility

- [x] 1.1 Model tickets, immutable client and number identity, optional details and stable activity link IDs.
- [x] 1.2 Test case-insensitive lookup, punctuation, leading zeros, blank input, duplicate links and independent same-number tickets across clients.
- [x] 1.3 Implement client-filtered search and recent suggestions with deterministic ordering, cross-project reuse and coverage for unlinked tickets.

## 2. Durable offline storage

- [x] 2.1 Add Room version 6 ticket and link tables, foreign keys, indices and the exported schema.
- [x] 2.2 Exercise upgrades from populated version 5 and earlier supported schemas, preserving existing IDs, notes, inactive projects, unassigned projects and reports.
- [x] 2.3 Load tickets and links consistently with the displayed day and observe catalogue changes without losing activity history.
- [x] 2.4 Commit activity fields, selected ticket changes and link differences atomically and test rollback, stale edits, duplicate creation, Retry, Discard and lost acknowledgements.
- [x] 2.5 Protect clients with retained tickets and block project client changes that invalidate saved links or session history, with actionable explanations and tests.

## 3. Timeline and editor

- [x] 3.1 Extend draft and history snapshots to retain link identities through recreation, deletion, Undo, Redo and project maintenance while resolving current shared details.
- [x] 3.2 Add removable chips, up to three recent suggestions, searchable choices and inline creation below Project without opening the keyboard on a suggestion tap.
- [x] 3.3 Support shared title and description editing, cancellation and details-only saves without overwriting notes or consuming activity history.
- [x] 3.4 Handle same-client changes, explicit removal of incompatible links, inactive assignments and missing legacy clients.
- [x] 3.5 Expose ticket numbers on cards where space permits and in accessibility labels at every zoom while retaining quick entry and tap-to-cancel.

## 4. Integration and Pixel trial

- [x] 4.1 Verify 30 minutes with three DSP work items, untagged ECP activity codes and Home exclusion in project and client totals before and after link changes, resizes, history restoration and offline restart.
- [x] 4.2 Exercise the original and client samples without touching working data and document the Pixel sequence, including keyboard access, large text, Back, rotation, cancellation and last-link removal.
