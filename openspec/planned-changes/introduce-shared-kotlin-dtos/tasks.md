## 1. Generate the shared read models

- [ ] 1.1 Configure a standalone shared Kotlin Multiplatform library with JVM and WasmJS targets and compatible Apollo tooling.
- [ ] 1.2 Generate the named week operation offline from the reviewed 24c.2 inputs and compare its name, parsed document and typed variables with all three application requests under `contract/graphql/samples/`.
- [ ] 1.3 Include the library from Android and Web and verify target selection, bytecode, Kotlin metadata and dependency resolution.

## 2. Decode and validate weeks

- [ ] 2.1 Exercise the same checked-in responses on JVM and WasmJS with Apollo’s Long adapter and preserve ordered aliases, nulls and exact values.
- [ ] 2.2 Reject GraphQL errors, incomplete results, owner and date mismatches, broken references, invalid revisions and incompatible catalogue records.
- [ ] 2.3 Verify time placement, increments, allocation readiness, unscheduled time and exclusive midnight boundaries on both targets.

## 3. Preserve write semantics

- [ ] 3.1 Implement explicit command and patch codecs with tests for omission, null, empty lists, base revisions and retained links.
- [ ] 3.2 Decode conflicts and receipts and test mismatched acknowledgements, lost replies and exact operation replay.

## 4. Verify the consumers

- [ ] 4.1 Exercise generated reads from Android unit tests and Web common tests and link the WasmJS consumer.
- [ ] 4.2 Document reproducible offline generation, SDK-free Web checks and how to refresh inputs after a reviewed schema change.
