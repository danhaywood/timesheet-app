## 1. Permanent project ownership

- [x] 1.1 Enforce first assignment and immutable client UUIDs in sample and Room writes, including inactive projects, stale drafts, competing first assignments and idempotent retries.
- [x] 1.2 Restrict the client picker and inline creation to new and unresolved projects and explain permanence before saving.
- [x] 1.3 Show the saved client read-only, correct client deletion guidance and remove project reassignment logic that depends on activity history while retaining ticket checks when moving activities.

## 2. Catalogue compatibility

- [x] 2.1 Add shared validation for client names, project codes, aliases and ticket numbers with tests for whitespace, locale, Unicode expansion, punctuation, leading zeros and exact length boundaries.
- [x] 2.2 Apply validation to editors, ticket search and creation, draft saves and transactional store checks while storing uppercase codes and supporting case-insensitive search.
- [x] 2.3 Migrate Room v6 codes, lookup keys and starter data to uppercase with the two ECP replacements and deterministic collision handling.
- [x] 2.4 Test competing creates and direct store writes against active, inactive and unlinked records in both stores.

## 3. Offline verification

- [x] 3.1 Exercise a fresh catalogue and populated Room v6 data, including unresolved projects, earlier client changes and tickets colliding only after uppercasing.
- [x] 3.2 Update Compose tests for creation, cancellation, rotation, client renaming, deactivation and restart and verify activity project changes, Undo, Redo and monthly totals still work.
- [x] 3.3 Run the Android debug build, unit tests and connected tests on the intended emulator and verify the offline flows with representative DSP and ECP data.

## 4. Pixel feedback

- [x] 4.1 Display uppercase project names and ticket numbers during editing while retaining title search and cursor positioning.
- [x] 4.2 Place validation beside the affected controls and scroll errors into view.
- [x] 4.3 Verify typing, replacement, title search and field errors with Android tests.
