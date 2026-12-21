## 1. Authorised reads

- [ ] 1.1 Add server-side operator scope resolution and tests for permitted owners, denied owners and anonymous access.
- [ ] 1.2 Implement a side-effect-free week projection with local dates, explicit revisions, exact time, readiness, catalogue references and client ticket lookup.
- [ ] 1.3 Integrate the generated viewer with authenticated sessions and restricted operations and fields, excluding fallback authentication and raw action access.
- [ ] 1.4 Test the actual Simple queries over HTTP, including sparse weeks, historical projects, nested access, direct identifiers and the alternate schema root.

## 2. Transactional writes

- [ ] 2.1 Add persistence for owner-scoped command receipts and revision evidence for affected inputs, including changes originating in Wicket.
- [ ] 2.2 Implement create, correct, delete and adjacent boundary commands through shared working-day operations with whole-day validation and one revision advance.
- [ ] 2.3 Resolve normalised client ticket identities and save membership atomically with each edit, preserving surviving allocations and distinguishing omitted links from removal.
- [ ] 2.4 Handle independent stale edits, incompatible changes, simultaneous first writes and optimistic commit races with tests for unchanged data on rejection.
- [ ] 2.5 Expose generated mutations returning explicit receipts and conflicts and test lost replies, changed payloads, cross-owner replay and intervening Wicket changes over HTTP.

## 3. Connected week

- [ ] 3.1 Separate the sample provider from a UUID-based common week model and retain the existing standalone preview tests and run configuration.
- [ ] 3.2 Add the Wasm GraphQL client with authenticated requests, owner selection, navigation, refresh and distinct loading, failure, empty and signed-out states.
- [ ] 3.3 Render all timed intervals through 24:00, separate unscheduled entries and show daily, weekly and project totals from exact durations.
- [ ] 3.4 Test late responses during navigation, the three demo owners, inactive projects and Andi's 249-minute rounding example.

## 4. Editing and recovery

- [ ] 4.1 Add accessible creation, correction, cancellation, confirmed deletion and shared boundary controls with owner-specific inputs and draft protection.
- [ ] 4.2 Add client-scoped ticket selection, creation and explicit removal, displaying allocation amounts and incomplete DSP status.
- [ ] 4.3 Retain commands on uncertain replies, retry unchanged requests, show conflicts alongside drafts and refresh after matching acknowledgements.
- [ ] 4.4 Test validation, partial responses, conflict resolution and cancellation in the common editor state and browser.

## 5. Hosting and verification

- [ ] 5.1 Package the connected Wasm assets on the application origin with Wicket navigation, protected routes, logout handling and cross-site request checks.
- [ ] 5.2 Configure persistent production storage, schema setup and demo exclusion and verify booking and receipt survival across a temporary database restart.
- [ ] 5.3 Document local startup, production configuration, HTTPS proxy routes, credential handling, backups and rollback.
- [ ] 5.4 Verify Wicket-to-Compose and Compose-to-Wicket edits in a browser and test anonymous access, expired sessions and rejected cross-site writes.
- [ ] 5.5 Run backend normal and demo verification, contract verification, web JVM tests and Wasm builds, checking that the independent preview still runs with the backend stopped.
