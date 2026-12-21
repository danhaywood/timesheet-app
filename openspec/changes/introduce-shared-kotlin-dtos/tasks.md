## 1. Prove the shared build

- [ ] 1.1 Create a standalone shared Kotlin Multiplatform build with JVM and WasmJS targets and a matching serialization plugin.
- [ ] 1.2 Include the library in both Gradle builds and prove a serializable type compiles and links in Android and Web with compatible Kotlin metadata, bytecode and runtime dependencies.
- [ ] 1.3 Provide the three contract fixtures to common tests from declared test-only inputs and configure JVM and WasmJS test execution.

## 2. Implement the weekly codec

- [ ] 2.1 Define immutable DTOs for the complete v2 hierarchy, including nullable fields, ticket policy and exact numeric types.
- [ ] 2.2 Add a strict JSON codec and common tests for structural round trips, nulls, large revisions, unsupported versions and malformed payloads.
- [ ] 2.3 Validate requested scope, local dates, absent days, identities, catalogue fields, revisions and client-scoped references with negative tests.
- [ ] 2.4 Validate increments, non-overlap, duration bounds, link amounts and readiness on both targets, preserving order and unscheduled work.

## 3. Verify both consumers

- [ ] 3.1 Exercise the final codec from Android unit tests and Web common tests and confirm WasmJS consumption without changing live application flows.
- [ ] 3.2 Document resolved tool versions, independent build and test commands and verification of SDK-free Web builds and fixture-free production outputs.
