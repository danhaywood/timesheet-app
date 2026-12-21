# Introduce shared Kotlin DTOs

[Activity 24c.2 on the roadmap](../../planned-changes/README.md) · [Mobile sync plan](../../planned-changes/synchronise-timesheets/proposal.md)

## Why

Android and Compose Web need the same interpretation of the [v2 weekly exchange](../../../contract/week-v2.md).
Sharing the Kotlin data transfer objects (DTOs), JSON codec and validation lets both applications test the format before connecting to a live v2 endpoint.

## What Changes

- Add a standalone Kotlin Multiplatform library in `shared/` with JVM and WasmJS targets.
- Consume the library from both existing Gradle builds and prove compatibility with an Android unit test and a Web consumer test.
- Decode and encode complete weeks with typed, immutable records and validate references, time, catalogue and readiness rules.
- Run the same positive and negative cases on JVM and WasmJS using the checked-in Dan, Seb and Andi fixtures.

## Capabilities

### New Capabilities

- `shared-week-dtos` defines the common Kotlin representation and its compatibility checks.

### Modified Capabilities

- `monorepo-workflow` allows both applications to consume the shared library while keeping independent build entry points.

## Impact

Changes are confined to the shared library, Gradle integration, consumer tests and build guidance.
Keep the [24c.1 contract](../archive/2026-12-21-align-timesheet-domain-models/proposal.md) and Maven tests independent.
Causeway projection, live web migration, Android storage, authentication and network calls remain in 24c.3–24c.7.
