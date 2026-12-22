# Generate shared Kotlin read models with Apollo

[Activity 24c.3 on the roadmap](../README.md) · [Mobile sync plan](../synchronise-timesheets/proposal.md) · Planned on `main` after 24c.2

## Why

The [trial](../../../contract/graphql-trial/README.md) established that Apollo models decode a complete week on JVM and WasmJS and compile for Android.
Generate both clients’ read models from the same reviewed [Causeway schema and named query](../../changes/archive/2026-12-22-align-causeway-timesheet-domain/proposal.md).
The mutation experiment exposed an opaque input, so patch and conflict semantics still need explicit Kotlin types.

## What Changes

- Build a shared Kotlin Multiplatform library under `shared/` and generate Apollo operation models offline using the 24c.2 inputs.
- Validate complete weekly responses, map ordered alias rows and preserve exact values across both targets.
- Define explicit command, patch, conflict and receipt codecs and exercise them against representative saves and retries.
- Verify Android and Compose Web consumption from their independent builds.

## Capabilities

### New Capabilities

- `shared-week-dtos` provides generated weekly read models, common validation and explicit write representations.

### Modified Capabilities

- `monorepo-workflow` allows both applications to consume the shared library while keeping independent build entry points.

## Impact

Keep Maven contract checks independent of the Gradle build.
Leave live integration to [Compose Web](../adopt-shared-dtos-in-web/proposal.md) and [Android](../align-android-timesheet-domain/proposal.md), which can proceed in parallel.
Keep local storage, identity mappings and delivery state in Android.
