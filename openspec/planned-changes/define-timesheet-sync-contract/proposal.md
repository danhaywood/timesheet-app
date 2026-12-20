# Agree how mobile and web edits merge

[Roadmap](../README.md) · Outline proposal

## Why

Independently valid edits can overlap after synchronization even when they have different IDs.

## Proposed scope

Describe stable IDs, versions, incremental reads, retries, idempotency, deletions and reference data. Compare day-level revisions with entry-level conflict handling. Decide whether proposals stay local. Keep the contract independent of the Causeway UI.

Include [clients](../../changes/archive/2026-12-20-manage-clients/proposal.md) as independently versioned records and require a client ID on each project.
Cover offline client creation followed by project creation, client renames and conflicting project reassignments.

Define how the [pending edit count](../synchronise-timesheets/proposal.md) maps to logical edits and server acknowledgements.
Cover retries, coalesced changes, Undo, deletions, conflicts and atomic edits affecting two allocations.

Synchronise the [activity archive flag](../archive-activities/proposal.md) independently of project retirement and activity deletion.
Include the [project sharing flag, ticket scopes and allocation links](../tag-activities-with-tickets/proposal.md).
Support activities with no ticket links, including an explicit removal of the last link.
Allow optional ticket details to change independently of activity notes.
Handle two devices creating the same number offline within one scope while keeping identical numbers in different scopes distinct.
Define how to reconcile a shared ticket assignment made while another device disables sharing.

## Demonstration

Walk through example exchanges for duplicate delivery, an offline deletion versus a web edit, and separately created Alpha 10:00–11:00 and Beta 10:30–11:30. Show how the conflict is surfaced without losing either edit.
