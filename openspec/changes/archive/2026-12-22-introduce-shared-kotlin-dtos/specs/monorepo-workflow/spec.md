## MODIFIED Requirements

### Requirement: Independent application roots
The repository SHALL contain the Android Gradle project in `android/`, the Compose Web project in `web/` and a shared Kotlin Multiplatform library in `shared/`, reserve `backend/` for Apache Causeway and reserve `contract/` for the shared synchronization contract.
Shared documentation, agent configuration and OpenSpec SHALL remain at the repository root.

#### Scenario: Inspect a fresh checkout
- **WHEN** a developer checks out the reorganised repository
- **THEN** the wrapper, Gradle settings, build files, properties, version catalog and `:app` module are under `android/`
- **AND** the root contains no Gradle or Maven build entry point
- **AND** tracked documentation identifies the purpose of `backend/` and `contract/` without requiring a backend build

#### Scenario: Work without a server
- **WHEN** a developer imports `android/` as a Gradle project with the Android prerequisites installed
- **THEN** the existing `:app` builds and runs with its original application ID from the reviewed schema and query in the checkout without running Maven, starting a service or manually generating sources

#### Scenario: Consume the shared library from both applications

- **WHEN** Android and Compose Web are built from their existing roots in a fresh checkout
- **THEN** both resolve the same local library without publishing it or copying sources
- **AND** Android compiles a JVM consumer test and Web compiles its WasmJS consumer and runs its JVM tests

#### Scenario: Verify the library without Android

- **WHEN** a developer runs the documented shared JVM and WasmJS tests and builds Web without an Android SDK
- **THEN** the tests execute on both runtimes and Web builds without configuring the Android application
- **AND** test fixtures come directly from the checked-in contract resources and stay outside production artifacts
