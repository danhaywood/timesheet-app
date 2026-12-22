# Explore a typed GraphQL week and generated Kotlin models

[Roadmap](../../../planned-changes/README.md) · [Mobile sync plan](../../../planned-changes/synchronise-timesheets/proposal.md) · Before 24c.2 on `backend`

## Why

Causeway exposes the current WeeklyEditor response as a GraphQL string, so a generator cannot see the bookings inside it.
Before committing to [hand-written shared Kotlin DTOs](../../../planned-changes/introduce-shared-kotlin-dtos/proposal.md), test whether Android and Compose Web can share Apollo Kotlin models generated from the actual GraphQL Simple schema.

## What Changes

- Restore the isolated [viewer comparison](../../../../contract/causeway-trial.md) and exercise a typed single-owner week through the application's access checks.
- Export the runtime schema and generate models offline from a named operation.
- Compare generated JVM and WasmJS results with the [weekly fixtures](../../../../contract/week-v2.md) and compile an Android consumer.
- Test a multi-link correction, conflict and replay separately to learn which inputs and receipts the viewer can express.
- Publish reproducible evidence and recommend how to sequence shared Kotlin work and [Causeway and Web alignment](../../../planned-changes/align-causeway-timesheet-domain/proposal.md).

## Capabilities

### New Capabilities

- `typed-graphql-week-trial` defines the evidence needed to decide whether to adopt generated reads and writes independently.

### Modified Capabilities

None.

## Impact

Use synthetic data, backend tests and isolated Kotlin builds with Apollo Kotlin.
Keep the deployed browser operations, versioned contract fixtures and production builds compatible.
Leave schema migration, mobile authentication and live sync to later changes.
Room rows, identity mappings, pending operations and retry state stay private to Android.
