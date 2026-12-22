# Monorepo workflow

## Purpose

Enable independent Android and Apache Causeway development in separate worktrees while sharing specifications and the synchronization contract.

## Requirements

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

### Requirement: Concurrent work in separate checkouts
The repository SHALL document how to keep Android development in the current checkout and start backend work on a separate branch in a sibling Git worktree from the same completed layout.
The single active OpenSpec change rule SHALL apply independently in each checkout.

#### Scenario: Start parallel work
- **WHEN** two worktrees start from the completed reorganisation with no active change
- **THEN** both contain the shared guidance and the same application directory layout
- **AND** an uncommitted edit or active change created in one checkout leaves the other checkout's files, index and active change list unchanged

#### Scenario: Choose verification for a change
- **WHEN** an agent follows the repository verification guidance for a backend-only change
- **THEN** the agent can perform the applicable checks without an Android SDK or emulator
- **AND** changes affecting both applications call for checks of both available builds
