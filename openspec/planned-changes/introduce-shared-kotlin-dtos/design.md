## Context

The [trial results](../../../contract/graphql-trial/README.md) cover synthetic data, a test-only policy and a separate Android consumer.
Use the application schema, named operation and response samples published in [24c.2](../../changes/archive/2026-12-22-align-causeway-timesheet-domain/proposal.md) for the shared library.

## Goals / Non-Goals

Share generated week reads, validation and explicit write codecs on JVM and WasmJS.
Keep authentication, networking, persistence and UI state in the applications.
Leave the trial reproducible as evidence.

## Decisions

### Generate from the saved schema and query

Use a standalone Kotlin Multiplatform Gradle build under `shared/` with JVM and WasmJS targets.
Start with composite build substitution from both existing Gradle projects.
Use the trial’s Kotlin 2.3.21 and Apollo 4.3.3 configuration as the compatibility baseline.
Check metadata, Java bytecode, Android plugin loading, Room generation and Wasm linking in the actual consumers.
Keep the shared and Web builds usable without an Android SDK.
Declare the reviewed schema and operation as build inputs, generate into the build directory and verify clean offline generation with warm dependency caches.
Use `contract/graphql/schema.graphqls`, `contract/graphql/TypedWeek.graphql` and the application samples in `contract/graphql/samples/`.
Exclude the experimental schema and requests under `contract/graphql-trial/`.
For each saved case compare the operation name, complete parsed document and typed variables emitted by Apollo with the request verified through EditorAccess in 24c.2.
Allow formatting differences only where the server accepts them.
Keep this check runnable without starting Causeway.

### Validate complete reads

Decode original response bytes with Apollo and its Long adapter before any JavaScript numeric conversion.
Check GraphQL errors, null collections and elements, requested owner and Monday, all seven dates and cross-record references before returning a week.
Validate canonical UUIDs, revisions, client ownership, ticket numbers, increments, non-overlap and readiness.
Preserve nullable values, activity order and complete ticket numbers.
Map ordered alias rows to their values.
Use the independent Maven expectations for semantic comparisons.
Keep server authorisation outside client validation.

### Model writes explicitly

The trial’s Rich mutation accepted a server-created bookmark, with no structured fields for client patches.
Use explicit codecs for commands, conflicts and receipts with a three-way distinction between omission, explicit null and empty membership.
Preserve operation UUIDs, base revisions and link identity and reject incomplete or mismatched acknowledgements.
Keep original requests available to the calling application for retry.
Reconsider generated writes only when the schema exposes structured inputs and full conflict results.

## Risks / Trade-offs

- A changed operation can compile while failing the server allowlist.
  Compare generated requests and verify application acceptance during integration.
- Nullable GraphQL rows can hide lost data.
  Reject incomplete results as a whole.
- Kotlin or Gradle plugin mismatches can break one consumer.
  Verify both independent builds before migration.

## Migration Plan

Land the library and consumer tests first.
24c.4 migrates the connected browser editor while 24c.5 maps generated reads to Room and preserves existing Pixel data and pending operations.
