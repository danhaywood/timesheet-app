## 1. Consolidate the weekly contract

- [ ] 1.1 Consolidate the schema, documentation and three owner fixtures under unversioned names, removing schema markers and the superseded standalone day payload.
- [ ] 1.2 Replace conversion checks with direct weekly assertions for exact seconds, revisions, notes, identities, allocations and nulls in the Maven suite.
- [ ] 1.3 Update affected examples and transport trials, remove obsolete helpers and verify existing scope, concurrency, receipt and recovery coverage.

## 2. Prove the shared build

- [ ] 2.1 Create a standalone shared Kotlin Multiplatform build with JVM and WasmJS targets and a matching serialization plugin.
- [ ] 2.2 Include the library in both Gradle builds and prove a serializable type compiles and links in Android and Web with compatible Kotlin metadata, bytecode and runtime dependencies.
- [ ] 2.3 Provide the three contract fixtures to common tests from declared test-only inputs and configure JVM and WasmJS test execution.

## 3. Implement the weekly codec

- [ ] 3.1 Define immutable DTOs for the complete weekly hierarchy, including nullable fields, ticket policy and exact numeric types.
- [ ] 3.2 Add a strict JSON codec and common tests for structural round trips, nulls, large revisions, unexpected fields and malformed payloads.
- [ ] 3.3 Validate requested scope, local dates, absent days, identities, catalogue fields, revisions and client-scoped references with negative tests.
- [ ] 3.4 Validate increments, non-overlap, duration bounds, link amounts and readiness on both targets, preserving order and unscheduled work.

## 4. Verify both consumers

- [ ] 4.1 Exercise the final codec from Android unit tests and Web common tests and confirm WasmJS consumption without changing live application flows.
- [ ] 4.2 Document resolved tool versions, independent build and test commands and verification of SDK-free Web builds and fixture-free production outputs.
