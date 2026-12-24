## 1. Owner policy and creation origin

- [x] 1.1 Persist recordsTimes and immutable origin in Causeway and update provisioning and fixtures for all three owners, testing restart and rejection of ordinary policy changes after booking.
- [x] 1.2 Enforce start presence, duration, increment and day bounds on all creation and correction paths, including Wicket and GraphQL, with negative tests for each owner.
- [x] 1.3 Assign WEB on interactive backend creation and IMPORT on both spreadsheet paths, testing unchanged UUID and origin after corrections, retries and reloads.
- [x] 1.4 Document and test upgrade handling for known and ambiguous legacy data on disposable stores, including rollback to a matching snapshot.

## 2. Overlap rules and reporting

- [x] 2.1 Separate trusted replicated day validation from manual writes and prove distinct overlapping UUIDs survive persistence without a public validation bypass.
- [x] 2.2 Check manual pairwise intersections transactionally, covering notes, partial reduction, deletion, newly conflicting pairs and failed atomic boundary edits while retaining both importers' existing checks.
- [x] 2.3 Calculate affected IDs, booked, union and excess seconds per full owner day and test adjacent, nested, coincident, three-way, cross-client and duration-only cases.
- [x] 2.4 Expose provisional warnings and exact totals through the backend report model and enforce a current-data finalisation check with separate ticket and overlap issues.
- [x] 2.5 Verify filtered reports block affected work without leaking restricted details and allow unaffected reports and corrected bookings.

## 3. Shared exchange

- [x] 3.1 Revise the canonical JSON schema, contract documentation, reference validators and fixtures for policy, provenance, timed Dan examples and overlapping replicated activities.
- [x] 3.2 Update TypedWeek and approved browser and mobile documents, regenerate reviewed schema and example responses, and test scope, field selection and preservation of both overlapping records.
- [x] 3.3 Regenerate shared Kotlin models and update common validation on both targets, testing exact revisions, nullable Seb starts, unknown origins, missing policy, invalid placement, duplicate IDs and retained overlaps.
- [x] 3.4 Adapt connected web mapping and correction payloads, verifying that coincident bookings survive decoding and clients cannot override origin.

## 4. Android and integration

- [x] 4.1 Migrate Room and local capture to retain ANDROID origin and timed placement while preserving established UUIDs, pending operations, ticket links, Undo and Redo.
- [x] 4.2 Update isolated MyWeek mapping and preview fixtures to retain origins and overlapping intervals, inspect early timed work and reject invalid Dan responses without changing local state.
- [x] 4.3 Exercise the two-booking demonstration across backend, contract and both clients using fixtures, including a correction that leaves a ticket issue outstanding.
- [x] 4.4 Verify the contract Maven suite, backend with the editor profile, shared JVM and browser targets, Android debug build, unit tests and targeted emulator suite against the same reviewed exchange.
