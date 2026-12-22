## 1. Map a validated week

- [x] 1.1 Add an Android adapter using the shared JVM library and independently supplied owner and Monday to produce an isolated complete week.
- [x] 1.2 Test the canonical Dan response, exact revisions, nullable fields, ordered aliases, preserved ticket numbers, absent days and rejection of foreign, unsupported or incomplete responses without side effects.

## 2. Upgrade offline storage

- [x] 2.1 Add Room schema 11 and a non-destructive migration from version 10 for owner-scoped references, day metadata, nullable values, exact placement and link amounts.
- [x] 2.2 Export the schema and test fresh installs and supported upgrades with populated catalogue, links and legacy pending operations through restart.
- [x] 2.3 Round-trip mapped records in an isolated database and verify absent versus empty days, null versus empty text and stable local and server identities.

## 3. Protect local edits

- [x] 3.1 Project complete days onto the editable grid, reserve crossing intervals, validate overlap and count applicable durations once.
- [x] 3.2 Preserve retained links and amounts through notes, resize and tag changes and update readiness when the policy is known.
- [x] 3.3 Extend pending snapshots and history while preserving legacy coalescing, dispatch, retry, conflict and replay protections.
- [x] 3.4 Test mixed days, notes-only saves, Undo and Redo, stale writes and transactional rollback across day, links and queue.

## 4. Verify Android alignment

- [x] 4.1 Run `./gradlew :app:assembleDebug :app:testDebugUnitTest` from `android/` and run `./gradlew :app:connectedDebugAndroidTest` with only the intended emulator connected.
- [x] 4.2 Document the offline upgrade, isolated fixture preview with pending work and retained link amounts after a notes edit in `manual-tests.md` and validate the change strictly.
