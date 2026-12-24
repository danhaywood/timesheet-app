## 1. Establish the H2 schema

- [x] 1.1 Capture the current EclipseLink schema on disposable H2 and inventory all tables, generators, key constraints, column definitions and indexes against the mappings.
- [x] 1.2 Write the initial timestamped SQL migration and compare the resulting schema to that inventory, excluding Flyway history and demo rows.
- [x] 1.3 Add the Boot-managed Flyway integration, use the application datasource, disable EclipseLink DDL and prove migration precedes Causeway JPA and fixture initialization.
- [x] 1.4 Verify demo and test startup, empty production startup, history on restart, constraint enforcement and generated IDs after reopening a populated store.

## 2. Verify migration and replay behaviour

- [x] 2.1 Enforce migration filename, UTC date and time, unique version and append-only release rules with passing and failing examples.
- [x] 2.2 Configure strict validation and test refusal of unmanaged schemas with and without rows, changed checksums, missing or future versions and failing SQL before request handling.
- [x] 2.3 Extend the file-backed restart tests with a test-only later migration and verify the saved week, business keys, period, ticket membership, revisions and Tailscale binding across upgrade and restart.
- [x] 2.4 Replay the original saved operation after upgrade and verify the same receipt, record counts and revisions.

## 3. Deploy and recover safely

- [x] 3.1 Update the upgrade helper to verify the cold backup before switching, disarm premature restart traps and stop on post-switch failure with the snapshot path.
- [x] 3.2 Test backup rejection, old launcher invocation, migration failure, failed readiness and successful activation in isolation, checking the old JAR never opens a potentially changed store.
- [x] 3.3 Document migration authoring and history checks, fresh install, guarded first switch from rehearsal H2, subsequent upgrades and recovery with matching data and release in the backend guide and runbook.
- [x] 3.4 Rehearse the first switch and a subsequent upgrade and full restore with disposable data, verifying the saved week, owner binding and receipt before resuming writes.
- [x] 3.5 Run the JDK 21 backend Maven verification with the editor profile, inspect packaged migrations for test leakage and verify deployment scripts and runbook commands.
