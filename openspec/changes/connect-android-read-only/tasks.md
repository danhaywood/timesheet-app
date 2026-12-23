## 1. Build the preview in parallel with 24c.6

- [ ] 1.1 Define the Android session and weekly read interface with a test-only fixture implementation supporting failures, delayed replies and expired sessions.
- [ ] 1.2 Build the shared request for Dan and the selected Monday, validate original bytes with the 24c.5 adapter and discard stale responses.
- [ ] 1.3 Add a labelled read-only week and catalogue view with week selection, loading, error, retry and return to offline work.
- [ ] 1.4 Test complete values, absent and empty days, partial and foreign responses, session changes and preservation of local work and history.

## 2. Review identities in parallel with 24c.6

- [ ] 2.1 Compare stable server references with local records and surface starter candidates, conflicting ownership, ambiguous and unsupported records.
- [ ] 2.2 Display existing local work separately from queued changes and deletions without inferring deletion from absence.
- [ ] 2.3 Persist explicit one-to-one confirmations separately from live references, scoped by server and owner, and reject stale decisions.
- [ ] 2.4 Test fresh preview UUIDs, restart, conflicting matches and unchanged Room records, totals and pending payloads.

## 3. Connect once the 24c.6 contract is agreed

- [ ] 3.1 Document the agreed endpoints, trusted owner source, credential handling, expiry, revocation and logout behaviour.
- [ ] 3.2 Implement the live transport, connection settings and sign-in using the agreed mobile flow.
- [ ] 3.3 Wire logout, server changes, unauthorised responses and offline recovery, including cancellation and local session cleanup.

## 4. Verify against the running 24c.6 backend

- [ ] 4.1 Exercise a real sign-in, weekly read, expiry, revocation, logout and network failure with pending local edits and verify no timesheet writes or subcontractor data.
- [ ] 4.2 Run the Android debug build, JVM tests and targeted emulator suite and record the live and offline scenarios in the manual testing pack.
