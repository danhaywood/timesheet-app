## Context

The [proposal](proposal.md) builds on the [contract examples](../../../contract/) and the [independent application roots](../../specs/monorepo-workflow/spec.md).
Both wrappers use Gradle 9.6.0.
Android uses AGP 9.5.3 with built-in Kotlin, a 2.2.10 Kotlin catalogue entry for Compose, KSP for Room and Java 11 bytecode.
Web uses Kotlin 2.3.21 with JVM and WasmJS, kotlinx.serialization JSON 1.8.1 and kotlinx.datetime 0.7.1.
The effective compiler and resolved dependency versions need checking in each consumer.

## Goals / Non-Goals

Provide a single typed Kotlin API for a complete week and verify equivalent behaviour on both runtimes.
Keep the Java projection, JSON GraphQL envelope, mutable edit drafts, patch semantics, Room mappings and owner authentication outside this change.
Keep server authorisation independent of client-side validation.

## Decisions

### Consolidate the contract before sharing it

Use the weekly shape established in 24c.1 and remove the top-level `schemaVersion` field from the schema and all fixtures.
No deployed consumer requires the earlier day payload or a version switch.
Replace the standalone day schema, example, conversion helpers and compatibility assertions with direct weekly tests.
Retain the day as a nested record and preserve entity and day revisions, operation IDs and receipt semantics for concurrent edits.
Keep tests for scope, exact seconds, ticket identity, corrections, retries and recovery.
Adapt affected transport trials to use the canonical values and keep their protocol-specific envelopes separate from the weekly payload.
Use neutral file and type names for the schema, reference checks and documentation.
Update live references without rewriting archived proposals.

### Prove the Gradle integration

Start with a standalone Gradle build under `shared/` included by both settings files using composite build substitution for the same coordinates.
Use the existing wrappers with a project directory argument to run the shared build.
A separate build isolates plugin resolution and allows Android Studio to keep its single application module.
Target JVM bytecode compatible with Android and WasmJS compatible with Web.
Start with the Web compiler line for Wasm compatibility and a matching Kotlin serialization plugin.
Check effective Kotlin metadata, JSON runtime resolution, Android debug packaging, Room generation and Web linking with a minimal serializable type before settling versions.
If composite substitution cannot select the correct variants, try including the same library as a subproject in each build with separate output directories.
Record the working configuration and any narrowly required version changes.

### Keep wire values explicit

Define read-only Kotlin records for week, owner, client, project, ticket, working day, activity and activity ticket, with a typed ticket policy.
Use kotlinx.serialization in common code and keep the public codec independent of JSON tree types.
Keep canonical UUID and ISO date strings, checked calendar arithmetic, integer local starts and Long revisions, durations, increments and allocation amounts.
Require all read fields even when nullable, emit nulls and preserve list order.
Use strict parsing, reject unknown fields and report validation failures with field or record context without logging private payloads.

### Validate one complete response

Check shape and ranges against the consolidated week schema and cross-record rules against the independent Maven reference checks.
Index identities and check owner and Monday against the caller’s requested scope.
The client cannot infer an exhaustive list of authorised IDs from a server response.
Keep synthetic access lists and expected booking IDs in the contract tests.
Check non-overlap on sorted timed entries without reordering the payload.
Recompute readiness using checked integer arithmetic and distinguish incomplete allocations from invalid data.
Treat all wire ticket numbers as complete.

### Use one fixture source

Feed the three checked-in JSON files into common tests through a Gradle task with declared inputs and generated test-only Kotlin resources or constants.
This avoids platform-specific file access and prevents production bundles from carrying sample data.
Compare parsed JSON trees and decoded records after round trips, including explicit nulls and exact Long values.
Execute tests on a WasmJS runtime as well as JVM.
Use consumer smoke tests to detect variant or linkage failures while leaving the existing ConnectedWeek and Android UI behaviour intact.

## Risks / Trade-offs

- Compiler incompatibility could force unnecessary application upgrades.
  Prove both consumers before adding the complete model and document resolved versions.
- Validation can drift from the independent Maven contract.
  Run both suites against the same fixtures and mutate one invariant at a time in negative tests.
- Simultaneous IDE builds may contend for generated output.
  Keep test inputs deterministic and verify clean builds from each root.

## Migration Plan

Land the consolidated contract and Kotlin consumer tests together.
In 24c.3 evolve WeekView in place and update ConnectedWeek and browser save commands in the same change.
Keep a single weekly projection and verify DayEdits conflict comparisons against the changed records.
Preserve Room migrations, existing Pixel data and pending edits through 24c.4.
Wire format consolidation has no effect on local database versions.
