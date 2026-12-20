## Context

[Activity 8a](proposal.md) replaces the nullable client label in Room schema 3.
The timeline references projects by UUID and monthly reports already sum saved minutes per project.
The normal installation currently seeds six projects and the debug timeline uses the same names independently.

## Goals / Non-Goals

Make one client reusable across projects, keep setup possible offline and preserve all recorded time during upgrades.
Leave allocation editing, project name uniqueness, palette order, Undo semantics and the fixed debug day unchanged.
Exclude client merges, per-entry overrides, remote storage and billing.

## Decisions

### Give clients their own identity

Use a clients table with a generated UUID, display name and unique normalised key.
Reuse displayName() and nameKey() to collapse whitespace and compare with Locale.ROOT.
Using names as foreign keys would make a spelling change an identity change.
Give projects an indexed clientId foreign key with restricted deletion.
Leave allocations linked only to projects so historical reports follow the current assignment without rewriting entries.

### Separate maintenance from selection

Expose Clients from Projects even when the catalogue is empty.
Show names alphabetically with linked project counts including inactive projects.
Allow removal only at zero references and check again inside the write transaction.
Use a searchable single selection in Projects with a labelled Add client action.
Saving a new client commits it independently and selects it in the preserved draft.
Cancelling the project keeps that saved client available for reuse.
Keep unsaved input on failures and use the same UUID on retries.
Compare saved state before updates so stale edits cannot overwrite new assignments.

### Support incomplete upgrades without inventing clients

Allow a null foreign key only for unresolved legacy rows.
Validate every new or edited project in the store as well as the form.
Show a Needs client list including inactive projects and allow assignment without changing their status.
Continue to allow timeline work with existing active projects while assignments are pending.
A synthetic shared client would combine unrelated time and a blocking setup wizard would interrupt time entry.

### Install the catalogue once

Use the [four-client catalogue](proposal.md#representative-sample-data) on creation and in a data-only Room migration from version 4 to 5.
Create missing clients with Home excluded, retaining any existing preferences.
Match existing names using the normalised key and fill missing assignments on matching projects.
Preserve custom projects and existing client links.
Remove untouched Alpha, Beta, Gamma, Delta and Admin rows only when no allocations reference them.
Retire referenced originals in place so their histories remain accessible.
Keep the separate six-project debug timeline unchanged.

### Derive both reports from the same saved minutes

Left join clients to the grouped project rows in the observable monthly query.
An inner join would drop unresolved projects from By project.
Store Include in client totals on the client, enabled by default except for the starter Home record.
Apply this preference across months only in By client so a rename cannot change eligibility.
Group eligible rows by client UUID, sort headings by normalised name and keep project order within each group.
Observe client changes alongside projects and allocations so both months reflect renames and reassignment.

## Risks / Trade-offs

- Reassignment changes earlier reports.
  Explain this before saving and suggest a separate project for a new engagement when historical grouping matters.
- A table rebuild can break foreign keys from aliases and allocations.
  Preserve dependent rows during migration, restore them in dependency order and verify row counts and foreign keys before committing.
- Repeating setup could undo user changes.
  Test renaming a starter project and reopening the database.

## Migration Plan

Export Room schemas 4 and 5 and chain earlier migrations through version 4.
In one migration transaction, visit projects in palette order and create one client per distinct nonblank key using the first cleaned spelling.
Preserve all project fields except the replaced label, populate references and leave blank assignments pending.
Derive the pending list from stored links so completed assignments survive restarts.
On failure roll back and offer retry without destructive recreation.
After a successful upgrade use a forward repair migration if needed because the previous binary cannot read schema 5.
