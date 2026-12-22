# Expose the typed Causeway week and export its schema

[Roadmap](../../../planned-changes/README.md) · [Mobile sync plan](../../../planned-changes/synchronise-timesheets/proposal.md) · 24c.2 on `backend`

## Why

The [GraphQL trial](../../../../contract/graphql-trial/README.md) proved that Apollo can decode a complete week, using fixture files and a test-only operation policy.
[24c.3](../../../planned-changes/introduce-shared-kotlin-dtos/proposal.md) needs a stable query and schema exercised against persisted data through the application's real access checks.

## What Changes

- **BREAKING** Replace versioned contract examples and standalone day payloads with one unversioned week while preserving independent record revisions, exact seconds and the executable transport comparisons.
- Store project descriptions separately from aliases and remove the independent activity archive flag without losing historical bookings or breaking imports.
- Expose one authorised GraphQL Simple read for an owner and local Monday with typed catalogue, days, activities and ticket links.
- Publish the application schema, named operation and verified request and response samples for offline generation.
- Keep the existing browser Week and Save operations, conflict checks and durable receipts working through the transition.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `timesheet-sync-contract` defines the canonical week and the inputs for generated read models.
- `timesheet-domain` preserves descriptions, aliases and historical bookings when the archive flag goes away.
- `timesheet-web-api` defines the permitted typed operation, scoped projection and compatibility with the existing editor.

## Impact

Change the Maven contract checks, Causeway domain and persistence, import comparisons, GraphQL access policy and integration tests.
Keep the application export separate from the trial snapshots.
Leave Apollo generation and explicit command codecs to 24c.3, [browser adoption](../../../planned-changes/adopt-shared-dtos-in-web/proposal.md) to 24c.4 and mobile authentication to 24c.6.
No Android storage changes or live mobile requests are included.
