## 1. Shared contract

- [ ] 1.1 Document v1 operations, owner scope, IDs, revisions, exact time values, field presence and error outcomes under contract/.
- [ ] 1.2 Add schemas, synthetic fixtures and a repeatable runner for valid and invalid exchanges, including midnight, duration-only work and owner isolation.
- [ ] 1.3 Test exclusion of the backend activity archive field, starter mapping, ambiguous matches, offline dependencies, client renames, rejection of legacy client changes even on unused projects and project deactivation and restoration.
- [ ] 1.4 Exercise ticket identity races, existing case variants, title-to-summary mapping, independent detail edits and omitted versus explicitly empty link lists.

## 2. Reconciliation and recovery

- [ ] 2.1 Implement reference day validation and test concurrent creation, compatible stale changes, overlap resolution and deletion versus editing.
- [ ] 2.2 Test atomic boundary edits and ticket moves, including preservation of link IDs and allocated hours, rollback, concurrent allocation changes and DSP readiness after duration or membership changes.
- [ ] 2.3 Model operation receipts and pending counts across local failure, restart, coalescing, Undo, Redo, conflict resolution, lost replies and duplicate delivery.
- [ ] 2.4 Exercise paged reads with concurrent writes, interrupted application, deletion markers and expired cursor recovery while edits remain pending.

## 3. Transport trial

- [ ] 3.1 Expose the same in-memory reference operations through isolated local GraphQL and REST adapters.
- [ ] 3.2 Run both from a Kotlin/JVM caller for a day summary, on-demand ticket details and a changed field selection.
- [ ] 3.3 Verify equivalent boundary updates, conflicting edits, partial failures and safe replay after dropping a committed response.
- [ ] 3.4 Publish reproduction steps, measured request counts and body sizes, integration trade-offs, limitations and a justified transport recommendation.

## 4. Verification

- [ ] 4.1 Run all examples and trial checks from a clean fixture and verify repeatable results against the documented outcomes.
- [ ] 4.2 Verify both existing builds with Android assembleDebug and testDebugUnitTest and backend Maven clean verify.
