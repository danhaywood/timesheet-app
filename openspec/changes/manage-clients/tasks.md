## 1. Client identity and local storage

- [x] 1.1 Model clients with stable UUIDs, normalised unique names and an inclusion preference, with unit tests for blank names, collisions and case-only renames.
- [x] 1.2 Export Room schema 4 with clients and indexed project references and migrate version 3 labels in palette order.
- [x] 1.3 Exercise upgrade paths from versions 1, 2 and 3 including duplicate labels, missing assignments, inactive projects, aliases, allocations, failure and retry.
- [x] 1.4 Implement transactional client writes and required project links with tests for stale saves, retries, missing references and restricted deletion.

## 2. Offline client and project management

- [x] 2.1 Add Clients to Projects with sorted names, linked counts, creation, rename, inclusion settings and removal of unused clients.
- [x] 2.2 Replace the optional text field with a required searchable picker and inline creation that preserves the draft and supports cancellation and retry.
- [x] 2.3 Show current assignments and explain the effect on earlier months before saving a change.
- [x] 2.4 Add a resumable Needs client list for active and inactive projects and verify continued timeline use during setup.
- [x] 2.5 Support project setup from the empty palette while retaining the isolated debug day.

## 3. Monthly reports

- [x] 3.1 Observe client changes in monthly queries and group included time by client UUID using current names and assignments.
- [x] 3.2 Explain omitted time and distinguish excluded, unresolved and empty months while preserving every project duration in By project.
- [x] 3.3 Test both months across rename, reassignment, inclusion changes, inactive projects, allocation edits and Undo.

## 4. End-to-end verification

- [x] 4.1 Use the four-client, thirteen-project starter catalogue from the proposal and verify the two BA-CM names remain distinct.
- [x] 4.2 Cover offline first use, validation, inline creation, cancellation, blocked deletion and partial upgrade completion across restart in Android UI tests.
- [x] 4.3 Verify DSP totals 1h 45m after rename and Domestic adds 30m only to By project when Home is excluded, then re-enable Home and reconcile both views.
- [x] 4.4 Preconfigure the catalogue on creation and upgrade, preserve prior work and check that edits survive reopening.
