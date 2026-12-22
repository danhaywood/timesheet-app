# Expose the typed Causeway week and export its schema

[Activity 24c.2 on the roadmap](../README.md) · [Mobile sync plan](../synchronise-timesheets/proposal.md) · Planned for IntelliJ on `backend`

## Why

The [typed GraphQL trial](../../../contract/graphql-trial/README.md) proved one-request reads and Kotlin generation with synthetic weeks and a test-only operation policy.
[24c.3](../introduce-shared-kotlin-dtos/proposal.md) needs a reviewed schema and named operation backed by persisted timesheets.

## Scope

### Establish one weekly contract

Use the [draft sync requirements](specs/timesheet-sync-contract/spec.md) when promoting this change.
Consolidate the weekly schema, documentation, reference checks and Dan, Seb and Andi fixtures under unversioned names.
Remove the schema marker, obsolete standalone day payload and conversion checks while retaining record revisions, exact seconds and independent Maven coverage for edits, scope, receipts and recovery.
Update dependent trial checks and examples so the experiments remain reproducible.

### Read a persisted week

Build a safe GraphQL Simple action taking owner and Monday as scalar parameters and returning typed Causeway view models.
Use the [trial query](../../../contract/graphql-trial/src/main/graphql/Week.graphql) as a starting point.
Resolve the authorised owner and filter both bookings and catalogue on the server before projection.
Keep web owner selection separate from the single-owner response.
Use the real EditorAccess policy for the named read, preserving request checks and blocking unapproved selections and direct entity access.
Leave mobile authentication to 24c.6.

Expose seven dates including absent days without creating rows, nullable starts and amounts, exact durations, ticket links, readiness, stable UUIDs and explicit revisions.
Include unused authorised clients, retired projects, ordered alias rows, descriptions, palette positions, prefixes and ticket details.
Declare nullable fields explicitly in Causeway.
Add project descriptions and remove independent activity archiving while retaining historical bookings and updating imports and domain requirements.
Keep the existing browser Week and Save operations working until [24c.4](../adopt-shared-dtos-in-web/proposal.md) replaces the browser read.
Preserve DayEdits conflict comparisons and durable receipts.

### Publish the generation inputs

Export the application’s GraphQlSource schema from an integration test.
Commit the reviewed schema, named query and representative request and response samples under contract/ separately from the trial snapshots.
Fail on unintended schema or operation drift and document reproducible refresh commands.
Keep schema export independent of a running client or Apollo build.
The generated schema describes more operations than the server permits.

## Demonstration

- Load persisted examples for each owner in one authorised request per week, including a shared project, an absent day and a fully empty week.
- Compare results with the canonical fixtures, including Andi’s exact minutes, Seb’s unscheduled work and Dan’s allocated ticket amounts.
- Check missing authentication, disallowed owner or catalogue access, invalid dates and modified documents against the real policy without the trial spy.
- Verify day counts, existing browser saves, stale edits and historical imports, then reproduce the schema snapshot from a clean build.
- Hand the reviewed generation inputs to 24c.3 before beginning the Web migration.
