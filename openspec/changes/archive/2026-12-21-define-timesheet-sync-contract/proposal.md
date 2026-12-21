# Agree how mobile and web edits merge

[Activity 13 on the roadmap](../../../planned-changes/README.md)

## Why

Dan can book TDA1 from 10:00 to 11:00 offline while the web app independently books TDA2 from 10:30 to 11:30.
Both edits have valid IDs, so Android and Causeway need a shared rule for detecting the overlap and preserving both versions for resolution.

## What Changes

- Publish a versioned contract with executable examples under [contract/](../../../../contract/) for Dan’s saved time, clients, projects, tickets and links.
- Specify how to match existing records, fetch changes incrementally and retry an edit safely after losing a reply.
- Validate edits against the whole working day and make shared boundary adjustments and ticket moves indivisible.
- Define when one pending edit appears or disappears across retries, conflicts, Undo and Redo.
- Keep each project with its original client and reject incompatible offline changes, even for unused projects.
- Preserve allocated hours when correcting bookings or moving tickets and recheck export readiness on both sides of a move.
- Run a local GraphQL and REST trial with the same data and operations, then recommend a transport based on measured results and integration effort.
- Compare Causeway Restful Objects, GraphQL Simple and GraphQL Rich over HTTP against the actual persistent domain and revisit the recommendation.

## Capabilities

### New Capabilities

- `timesheet-sync-contract` defines the shared rules, example exchanges and criteria for choosing a transport.

### Modified Capabilities

None.

## Impact

The [Causeway domain](../../../specs/timesheet-domain/spec.md) and [mobile synchronisation](../../../planned-changes/synchronise-timesheets/proposal.md) will use these examples as acceptance tests.
Before live sync, Android must stop offering project reassignment and Causeway must retire its independent activity archive action.
The contract uses project status for palette visibility and carries no activity archive flag.
This change uses isolated fixtures and leaves production endpoints, mobile networking, background work, conflict screens and the pending counter UI for later activities.
