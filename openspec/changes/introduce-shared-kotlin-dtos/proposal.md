# Introduce shared Kotlin DTOs

[Activity 24c.2 on the roadmap](../../planned-changes/README.md) · [Mobile sync plan](../../planned-changes/synchronise-timesheets/proposal.md)

## Why

No deployed client depends on the earlier day format.
Android and Compose Web can share one weekly exchange defined in [contract/](../../../contract/).
Sharing the Kotlin data transfer objects (DTOs), JSON codec and validation lets both applications test the format before connecting to the live weekly endpoint.

## What Changes

- **BREAKING** Replace the versioned day and week examples with one weekly schema and fixture set, removing schema markers and conversion code while retaining record revisions.
- Add a standalone Kotlin Multiplatform library in `shared/` with JVM and WasmJS targets.
- Consume the library from both existing Gradle builds and prove compatibility with an Android unit test and a Web consumer test.
- Decode and encode complete weeks with typed, immutable records and validate references, time, catalogue and readiness rules.
- Run the same positive and negative cases on JVM and WasmJS using the checked-in Dan, Seb and Andi fixtures.

## Capabilities

### New Capabilities

- `shared-week-dtos` defines the common Kotlin representation and its compatibility checks.

### Modified Capabilities

- `timesheet-sync-contract` defines one unversioned weekly format with exact seconds and independent entity revisions.
- `monorepo-workflow` allows both applications to consume the shared library while keeping independent build entry points.

## Impact

Update contract documentation, schemas, examples and Maven tests alongside the shared library and both Gradle builds.
Keep the [24c.1 archive](../archive/2026-12-21-align-timesheet-domain-models/proposal.md) intact and the Maven reference suite independent of the Kotlin library.
24c.3 updates Causeway’s WeekView and its Compose Web consumer together.
Android storage, mobile authentication and connection follow in 24c.4–24c.6.
