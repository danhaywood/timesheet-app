# Explore a typed GraphQL week and generated Kotlin models

[Roadmap](../README.md) · [Mobile sync plan](../synchronise-timesheets/proposal.md) · Before 24c.2 on `backend` in IntelliJ

## Why

The current WeeklyEditor returns a JSON string, so a GraphQL generator sees only a string.
Determine whether Causeway GraphQL Simple can expose a complete authorised week as typed fields and whether Apollo Kotlin can generate models that Android and Compose Web can share.
Use the results to decide how to resume [24c.2](../introduce-shared-kotlin-dtos/proposal.md).

## Proposed trial

1. Restore the [viewer comparison](../../../contract/causeway-trial.md) by registering the missing InvoicingPeriods dependency in [TrialConfiguration](../../../backend/viewer-trial/src/test/java/com/danhaywood/timesheetapp/TrialConfiguration.java).
   Reproduce the baseline with JDK 21 and `mvn -B -f backend/pom.xml -Pviewer-trial clean verify` from the worktree root.
2. Expose a safe action with scalar week parameters and a read-only Causeway view model containing the owner, catalogue, days, activities and ticket links.
   Use synthetic data and the [24c.1 fixtures](../../../contract/src/test/resources/) for comparison, retaining entity revisions and omitting schema version markers.
3. Export the actual GraphQlSource schema in a backend test.
   The hand-written GraphiQL documentation describes the existing string operations.
   Generate Kotlin models from the exported schema and a named weekly query and document how to regenerate them offline from the schema file.
4. Exercise the generated document and variables through the application’s EditorAccess checks.
   Verify the permitted read has no creation side effects and that anonymous, out-of-scope and unapproved operations remain blocked.
   Keep the raw viewer trial and its fallback identity isolated from the application.
5. Parse the same response on JVM and WasmJS and compile an Android consumer.
   Check absent dates, null starts and allocations, exact seconds, ticket numbers with leading zeros and revision 9007199254740993.
   Record any required scalar adapters, nullability checks and build constraints.
6. Try an atomic correction involving multiple ticket links and a typed receipt.
   Check whether generated inputs can express omitted, cleared and replaced fields or only object references and mementos.
   Verify conflict handling and safe replay after a lost response, recording any limits separately from read support.

## Decision and handoff

Record reproducible commands, the schema and operation, observed results and a recommendation for reads and writes separately.
If generation works, identify where to produce the schema before client generation and revisit the order of 24c.2 and [24c.3](../align-causeway-timesheet-domain/proposal.md).
Otherwise document which fields or operations still require hand-written types or adapters.
Keep Room rows, identity mappings, pending operations and retry state internal to Android.
Leave production migration, mobile authentication and live synchronisation to later changes.
