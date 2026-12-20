# Agree how mobile and web edits merge

[Roadmap](../README.md) · Outline proposal

## Why

Independently valid edits can overlap after synchronization even when they have different IDs.

## Proposed scope

Describe stable IDs, versions, incremental reads, retries, idempotency, deletions and reference data.
Compare day-level revisions with entry-level conflict handling.
Decide whether proposals stay local.
Keep the contract independent of the Causeway UI.

Include [clients](../../changes/archive/2026-12-20-manage-clients/proposal.md) as independently versioned records and require a client ID on each project.
Cover offline client creation followed by project creation, client renames and rejection of any change to an existing project’s client.

Define how the [pending edit count](../synchronise-timesheets/proposal.md) maps to logical edits and server acknowledgements.
Cover retries, coalesced changes, Undo, deletions, conflicts and atomic edits affecting two allocations.

Synchronise the [project’s active status](../../specs/project-management/spec.md) on deactivation and reactivation.
Keep existing activities and ticket links intact and propagate activity deletion separately.
Scope Android synchronisation to Dan's activities and keep subcontractor imports on the backend.
Include [client-scoped tickets and activity links](../../changes/archive/2026-12-20-tag-activities-with-tickets/proposal.md).
Define how an offline edit preserves backend ticket amounts or triggers renewed reconciliation.
Treat a ticket move as one logical edit affecting both activities.
Support activities with no ticket links, including an explicit removal of the last link.
Allow optional ticket details to change independently of activity notes.
Handle concurrent creation of the same ticket number for one client and preserve separate identities across clients.
Reject an offline attempt to replace an existing project’s client even when it has no activities.
Agree how to match starter records created independently with different UUIDs.

### Trial GraphQL as an alternative to REST

Keep the sync rules independent of the API choice.
Prototype a GraphQL query that fetches a day with project names and ticket numbers, then request ticket details only when the editor needs them.
Try a mutation that moves a shared boundary and retry it after a lost acknowledgement.
Compare the same flows with REST for request count, payload size and the effort to change the fields the Android app needs.
Check that the app can distinguish an acknowledged edit from a conflict or a partial failure.
Record whether the flexibility is worth the implementation effort in Android and Apache Causeway before choosing the API.

## Demonstration

Walk through example exchanges for duplicate delivery, an offline deletion versus a web edit, and separately created Alpha 10:00–11:00 and Beta 10:30–11:30. Show how the conflict is surfaced without losing either edit.
