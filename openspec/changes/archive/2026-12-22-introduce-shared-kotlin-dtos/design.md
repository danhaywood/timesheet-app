## Context

The [trial results](../../../../contract/graphql-trial/README.md) cover synthetic data, a test-only policy and a separate Android consumer.
Use the application schema, named operation and response samples published in [24c.2](../2026-12-22-align-causeway-timesheet-domain/proposal.md) for the shared library.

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
Follow the [application request checks](../../../../contract/graphql/README.md) for all three owners.
Keep the document within 4096 characters and preserve selections, arguments and variable types when comparing parsed operations.
Require exactly `owner` and `monday` as strings with a canonical lowercase UUID and ISO local Monday.
Exercise a changed selection, an extra variable and a changed variable type as negative controls.
Keep this check runnable without starting Causeway.

### Validate complete reads

Decode original response bytes with Apollo and its Long adapter before any JavaScript numeric conversion.
Check GraphQL errors, null collections and elements, requested owner and Monday, all seven dates and cross-record references before returning a week.
Validate canonical UUIDs, revisions, client ownership, ticket numbers, increments, non-overlap and readiness.
Preserve nullable values, activity order and complete ticket numbers.
Map ordered alias rows to their values.
Extract `data.simple.timesheet_WeeklyEditor.typedWeek` and compare the mapped values with the [independent weekly fixtures](../../../../contract/week.md).
Use the original bytes of each application response on both targets and generate a test-only revision of 9007199254740993 before parsing.
Distinguish an explicitly null field from an omitted selection and reject incomplete results before exposing them to consumers.
Keep server authorisation outside client validation.

### Model writes explicitly

The trial’s Rich mutation accepted a server-created bookmark, with no structured fields for client patches.
Use the existing [DayEdits command and result](../../../../backend/webapp/src/main/java/com/danhaywood/timesheetapp/DayEdits.java) and [WeekView](../../../../backend/webapp/src/main/java/com/danhaywood/timesheetapp/WeekView.java) base records as the wire references for Save.
Keep the generated read types separate from the base day and project snapshots used for conflict checks.
Use explicit codecs for commands, conflicts and receipts with a three-way distinction between omission, explicit null and empty membership.
Preserve operation UUIDs, base revisions and link identity and reject incomplete or mismatched acknowledgements.
Only a complete matching `accepted` result with a nonnegative revision acknowledges a save.
Retain attempted and current values on `conflict` and surface `invalid` separately from transport failures.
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
