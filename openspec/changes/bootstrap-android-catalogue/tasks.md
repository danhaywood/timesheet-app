## 1. Verified catalogue snapshot

- [ ] 1.1 Reuse the authenticated MyWeek read and shared validator to produce a setup candidate with the verified owner, timed policy and complete catalogue while excluding all activity and day data and references.
- [ ] 1.2 Define a versioned baseline representation keyed by owner and business identity, testing exact revisions, ownership, nullable fields, alias order, palette positions, inactive records and distinct ticket numbers.

## 2. Durable installation

- [ ] 2.1 Add Room installation state and baseline storage with a schema export and forward migration from version 14, testing upgrades through versions 12 and 13 with existing records, bindings, references and pending work.
- [ ] 2.2 Separate sample and test starters from fresh working database creation and provide explicit fixtures for tests that require an established store.
- [ ] 2.3 Install the confirmed catalogue in dependency order with references, agreed values and the completion marker in a single guarded transaction, proving no working days, bookings or pending operations are generated.
- [ ] 2.4 Test unexpected populated stores, repeated confirmation, injected rollback, lost acknowledgement and restart, including a catalogue with no active projects and an edit that leaves its baseline unchanged.

## 3. First-launch experience

- [ ] 3.1 Route startup from Room before starting working-day observers and date callbacks, covering storage failure, fresh setup, an established baseline and a migrated offline store with no baseline.
- [ ] 3.2 Present the Serve address, Tailscale guidance, Check connection and isolated sample route, testing an offline launch and return from sample without working data.
- [ ] 3.3 Show verified owner, recording mode, increment, actual counts and local booking limitations with accessible Get started and Change server controls.
- [ ] 3.4 Retain the checked candidate across rotation, reject stale responses and invalidate it on cancellation, disconnect or address change, testing failed and duplicate checks and restart before confirmation.
- [ ] 3.5 Confirm using the reviewed snapshot without another request, handle retry safely and open Local on the current date after commit, including a date change during review.
- [ ] 3.6 Keep later checks and preview isolated and verify unrestricted offline capture and catalogue maintenance after disconnect, denied access, owner mismatch and process restart.

## 4. Android acceptance

- [ ] 4.1 Add a disposable emulator setup path and update the Android agent guide and launch tests for fresh, migrated, confirmed offline and isolated sample sessions.
- [ ] 4.2 Verify the Android debug build, JVM tests and API 37 instrumentation suite with synthetic MyWeek replies, including enlarged text, TalkBack and a complete first-launch to offline restart walkthrough.
