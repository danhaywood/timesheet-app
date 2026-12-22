## Context

The [web API](../../specs/timesheet-web-api/spec.md) already requires scoped reads and durable receipts.
WeeklyEditor serialises WeekView, which includes an owner selector and embeds client data in projects.
That loses clients without projects and gives Apollo only a string.
The [24c.1 design](../archive/2026-12-21-align-timesheet-domain-models/design.md) provides independent reference examples.

## Goals / Non-Goals

Determine how much of the exchange the actual viewer and Kotlin toolchain can represent end to end.
Keep the existing editor and contract tests running independently.
Exclude production authorisation changes, persistence migration, UI work and live device networking.

## Decisions

### Separate viewer discovery from application access

Register InvoicingPeriods in TrialConfiguration to restore the three-viewer baseline.
Keep its fallback user and raw access confined to loopback tests.
Load the candidate service only in an application test context and export its GraphQlSource schema with SchemaPrinter, following ViewerTest.
The GraphiQL documentation for the string operations cannot establish the generated field types.

Use the real EditorAccess filter and interceptor with an opt-in test operation registration.
Match the complete generated document including any generated selections and check its variables per operation.
Preserve session, exact origin, POST, X-Timesheet and size checks and the existing Week and Save rules.
Test with registration absent as well.
The current operator can see every owner, so restrict the signed-in principal to a synthetic server-side owner and client list for the scoped test.
Include a second real fixture owner sharing a project to distinguish denial from an unknown ID.

### Project one authorised week

Use a SAFE action taking owner UUID and local Monday as scalars.
Select permitted catalogue records and that owner's bookings before building read-only Causeway view models.
Represent relationships by stable IDs and include independent clients even without projects.
Build the seven dates in memory and compare database state before and after.
Compare Dan, Seb and Andi separately against their fixture values, excluding only the schema marker from expected data.
Report fields unavailable in today's domain separately from viewer limitations and identify any fixture-only values.

### Generate from a reproducible snapshot

Keep the exported schema, named operation and synthetic response under version control with a regeneration and drift check.
Pin the Gradle and Apollo toolchain and generate into build output from local files after dependency resolution.
Send the generated document and serialised variables over HTTP and feed the same response bytes to JVM and WasmJS tests.
Compile an Android consumer that accesses nested generated fields.
This keeps the trial independent of a running server during client builds.

Check the actual scalar encoding before choosing adapters.
If numeric parsing loses precision, try a decimal string mapped to Kotlin Long and record the extra mapping.
Check required selections and GraphQL errors before accepting data, including when generated types allow unexpected nulls.

### Evaluate writes independently

Inspect the generated mutation arguments before designing the correction.
Attempt one operation carrying its UUID, owner, base revisions and a patch spanning multiple links.
Use the existing transactional edit and receipt logic where possible.
Compare omitted fields, explicit null and empty or replacement lists at the server.
If the viewer accepts only references, mementos or JSON, show the schema limitation and run the applicable conflict and replay checks through the existing command as a control.
Report exactly which checks exercised generated types.

## Risks / Trade-offs

- A synthetic projection can conceal missing persistence support.
  Record the source of each discrepancy and withhold a full compatibility verdict for untested fields.
- A successful JVM run can hide Web precision or dependency failures.
  Require independent target results and preserve a minimal reproducer for each blocker.

## Migration Plan

The trial needs no deployment.
Remove the test registrations and isolated consumers to retire it.
If reads succeed, schedule backend schema export ahead of client generation and keep validation explicit.
If generation fails, identify where the paused DTO plan must supply types or codecs.

## Open Questions

Can Simple expose the full nested projection without opaque values?
Which adapters and validation remain necessary across targets?
Can a single generated mutation preserve patch intent and return a typed replayable receipt?
