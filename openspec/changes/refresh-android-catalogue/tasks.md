## 1. Compare catalogue snapshots

- [ ] 1.1 Define typed comparison of working and agreed catalogue values by business key, including ticket client codes, nulls, alias order and exact revisions.
- [ ] 1.2 Plan inserts, clean updates, unchanged rows and deferrals from the complete verified projection, baseline, reservations and all pending targets.
- [ ] 1.3 Add JVM tests for independent field changes, equal values with pending operations, local deletion, missing records, collisions, blocked dependencies and invalid revisions or ownership.

## 2. Persist accepted changes

- [ ] 2.1 Read current rows, installation, references, baseline and pending targets together inside the refresh transaction and reject inconsistent state.
- [ ] 2.2 Apply accepted clients, projects, aliases and tickets in dependency order with stable local IDs and atomic reference and baseline updates, bypassing queue recording.
- [ ] 2.3 Test Room rollback, retry, restart, new inactive and unused records, retirement and restoration with historical bookings, and zero writes on identical refresh.
- [ ] 2.4 Verify protected and unrelated queued edits survive exactly, including mixed ticket and activity operations and edits committed during download.

## 3. Connect the Local timeline

- [ ] 3.1 Reuse the verified MyWeek catalogue read with installed owner and binding checks, single in-flight request, stale result rejection and isolation from Server preview.
- [ ] 3.2 Add Local overflow Refresh catalogue, safe editing guards and guidance for disconnected and legacy stores while retaining existing Server controls.
- [ ] 3.3 Show accessible progress, counts and deferred record details with explicit retry and preserve local status, pending count, date, zoom and scroll.

## 4. Verify the Android experience

- [ ] 4.1 Exercise successful, unchanged and partially deferred refreshes from Local with synthetic replies on API 37, including rotation, large text and accessibility checks.
- [ ] 4.2 Exercise denied access, offline retry, invalid replies, disconnect and rebind races, unfinished edits and isolated Server refresh with no unintended writes.
- [ ] 4.3 Verify the Android debug build, JVM tests and emulator suite including bootstrap, catalogue management and preview regressions.
