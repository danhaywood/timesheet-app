## 1. Shared contract

- [x] 1.1 Document v1 operations, owner scope, IDs, revisions, exact time values, field presence and error outcomes under contract/.
- [x] 1.2 Add schemas, synthetic fixtures and a repeatable runner for valid and invalid exchanges, including midnight, duration-only work and owner isolation.
- [x] 1.3 Test exclusion of the backend activity archive field, starter mapping, ambiguous matches, offline dependencies, client renames, rejection of legacy client changes even on unused projects and project deactivation and restoration.
- [x] 1.4 Exercise ticket identity races, existing case variants, title-to-summary mapping, independent detail edits and omitted versus explicitly empty link lists.

## 2. Reconciliation and recovery

- [x] 2.1 Implement reference day validation and test concurrent creation, compatible stale changes, overlap resolution and deletion versus editing.
- [x] 2.2 Test atomic boundary edits and ticket moves, including preservation of link IDs and allocated hours, rollback, concurrent allocation changes and DSP readiness after duration or membership changes.
- [x] 2.3 Model operation receipts and pending counts across local failure, restart, coalescing, Undo, Redo, conflict resolution, lost replies and duplicate delivery.
- [x] 2.4 Exercise paged reads with concurrent writes, interrupted application, deletion markers and expired cursor recovery while edits remain pending.

## 3. Transport trial

- [x] 3.1 Expose the same in-memory reference operations through isolated local GraphQL and REST adapters.
- [x] 3.2 Run both from a Kotlin/JVM caller for a day summary, on-demand ticket details and a changed field selection.
- [x] 3.3 Verify equivalent boundary updates, conflicting edits, partial failures and safe replay after dropping a committed response.
- [x] 3.4 Publish reproduction steps, measured request counts and body sizes, integration trade-offs, limitations and a justified transport recommendation.

## 4. Verification

- [x] 4.1 Run all examples and trial checks from a clean fixture and verify repeatable results against the documented outcomes.
- [x] 4.2 Verify both existing builds with Android assembleDebug and testDebugUnitTest and backend Maven clean verify.

## 5. Built-in Causeway comparison

- [x] 5.1 Boot the existing backend with isolated fixtures and test-only Restful Objects, Simple and Rich viewers.
- [x] 5.2 Verify equivalent HTTP reads, boundary writes and replay behaviour and collect measurements.
- [x] 5.3 Publish the client and server trade-offs, updated recommendation and reproducible verification steps.
