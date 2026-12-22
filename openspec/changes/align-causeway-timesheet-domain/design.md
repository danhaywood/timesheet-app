## Context

[24c.1](../archive/2026-12-21-align-timesheet-domain-models/design.md) defines fixture semantics.
The [trial](../../../contract/graphql-trial/README.md) proved typed transport but read fixture files, replaced the operation policy in a test and used a Java-generated bookmark for writes.
Today's WeeklyEditor serialises WeekView as a string, embeds client data in projects and returns an owner selector.
DayEdits uses that shape for conflict comparisons.

## Goals / Non-Goals

Give 24c.3 reviewed generation inputs and prove the real application serves a complete authorised week in one request.
Keep Maven independent of Gradle.
Defer replacing the connected editor, changing command semantics, adding structured mutations, issuing mobile credentials and connecting Android.

## Decisions

### Preserve one meaning across the contract and GraphQL

Keep the canonical JSON week under contract test resources and remove schema markers and day conversion code.
Retain stable per-record revisions, the edit and recovery tests and the REST and GraphQL comparisons.
Derive day-specific trial examples from the week where needed.
Unwrap the GraphQL data envelope and map ordered alias rows to strings for comparison.
Check errors and completeness before mapping so a partial response cannot pass as an empty collection.

### Separate the typed projection from WeekView

Add a SAFE action using scalar owner UUID and ISO local Monday.
Use a read-only Causeway view model with explicit optionality for missing day IDs, starts, allocations, notes, prefixes and descriptions.
Represent revisions as Long, local times and durations as integer seconds, ticket numbers as strings and references by UUID.
Select the owner and dates in the database and fill missing dates in memory.
Return authorised clients independently of project usage, including clients without projects.
Use stable ordering for dates, bookings, catalogue and links and preserve alias order.

Resolve the caller's allowed owners and catalogue on the server.
The current administrative operator can manage all owners.
Use restricted server-side grants in integration tests to exercise the same projection and policy for narrower access.
Keep grants independent of the client-supplied owner and of the expected response.
Reject inaccessible owners and prevent excluded clients, projects, tickets or bookings from entering the result.
Fail closed on broken references.
Keep the existing owner selector and WeekView command base available to the old editor.

### Approve one operation

Use the name TypedWeek with owner and monday variables.
Compare the complete parsed document with the approved query using the existing EditorAccess formatting convention.
Check the operation name when supplied, exact variable keys, types, lengths, valid UUID and Monday before execution.
Preserve login, same-origin POST, header and request bounds.
Keep the old string input rules confined to Week and Save.
Exercise actual HTTP requests without the trial spy or fallback identity.
Keep private schema export separate from browser documentation and access.

### Publish a reproducible handoff

Use `contract/graphql/schema.graphqls`, `contract/graphql/TypedWeek.graphql` and `contract/graphql/samples/` for the application.
Print GraphQlSource in the normal application context without the typed-week trial profile.
Build deterministic test databases from the three reference cases with stable test identities and explicit expected revisions.
Use persisted entities for the HTTP read and compare every projected field with independently checked fixtures.
Keep the precision probe separate if the database generates small initial revisions.
Capture the approved request and original response for each case.
Compare documents by parsed structure and variables by typed value so harmless printing differences are tolerated.
24c.3 checks Apollo's emitted requests against these inputs.

Keep `contract/graphql-trial/` independently reproducible.
Domain metadata changes can alter its full schema too.
Review and refresh affected trial snapshots and adapt its marker-removal assertion when canonical fixtures lose that field.
Keep the historical trial decisions intact.

## Risks / Trade-offs

- Old persistent databases use EclipseLink create-tables and cannot rely on it to add columns.
  Rehearse the schema upgrade on a copy with existing bookings and receipts.
- Removing the archive flag affects Seb's import comparison and preview.
  Update both and repeat import and duplicate-detection checks.
- A trusted operator with broad access can conceal incorrect scope filtering.
  Exercise shared projects, extra catalogue entries and a denied owner using restricted grants.

## Migration Plan

Add a nullable project description independently of aliases.
Preserve existing rows, IDs, revisions, allocations and receipt content when retiring the archive property and action.
Document handling of the legacy column, backup, upgrade, verification and rollback before removing stored data.
Keep old browser operations until 24c.4.
Publish reviewed generation inputs together and regenerate clients only in 24c.3.
