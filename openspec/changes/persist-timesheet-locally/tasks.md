## 1. Establish local records

- [ ] 1.1 Separate the date, project identity and time-grid rules from the sample fixture and retain deterministic preview and gesture test data.
- [ ] 1.2 Verify compatible Room and Kotlin tooling, add dependencies to the version catalogue and configure schema export for `:app`.
- [ ] 1.3 Implement project and dated allocation records, keys, indexes and one-time project initialisation with no work entries.
- [ ] 1.4 Configure database exclusions for backup and transfer and verify the packaged configuration.

## 2. Make completed edits durable

- [ ] 2.1 Expose a repository Flow of coherent, ordered day snapshots with stable UUID mappings and explicit loading and read failure handling.
- [ ] 2.2 Refactor timeline validation into reusable operations and recheck date and snapshot inside a serialised transaction for every mutation.
- [ ] 2.3 Route single and paired edits, editor saves, confirmed deletion and Undo through the transaction path while keeping previews and drafts in memory.
- [ ] 2.4 Coordinate pending, success, failure, retry, discard and stale data recovery without duplicate entries, stale emissions or lost undo history.

## 3. Connect the working timeline

- [ ] 3.1 Open the current local day through lifecycle-aware state and replace sample messaging with date, device-only storage and save status.
- [ ] 3.2 Handle midnight, foreground resume and time-zone changes with a safe switch to today after resolving pending work.
- [ ] 3.3 Provide a debug-only sample launch independent of the real database and adapt the existing sample instrumentation and previews.
- [ ] 3.4 Add accessible Previous, Next, Today and date picker controls to the working timeline and keep the debug day fixed.
- [ ] 3.5 Bind loading, editing and retry to the selected date, guard outstanding edits and discard obsolete query results.
- [ ] 3.6 Preserve the selected day on recreation and keep zoom, visible time and palette position across date changes while clearing transient state and Undo.

## 4. Prove recovery and isolation

- [ ] 4.1 Unit test local dates, daylight-saving changes, travel, 23:45–24:00, invalid submissions, per-date isolation and undo lifetime.
- [ ] 4.2 Use a temporary file-backed database to verify seeding, identity, each edit kind, undo, deletion of the final entry and reopening after close.
- [ ] 4.3 Inject failure between paired writes, failed reads, failed Undo, stale edits and uncertain acknowledgements and verify safe recovery and idempotent retry.
- [ ] 4.4 Test activity recreation, repeated submissions while saving, error recovery, sample isolation and regression coverage for zoom, both palettes and touch editing.
- [ ] 4.5 Update the emulator guide and run the Android build, unit and connected checks, including fresh sample screenshots and normal airplane-mode force-stop trials after save and delete.
- [ ] 4.6 Test calendar boundaries, picker cancellation, zone conversion, recreation, rapid navigation and attempts to switch during pending or failed writes.
- [ ] 4.7 In airplane mode edit the same slot on two dates, switch with all four controls and verify both days independently after restart.
