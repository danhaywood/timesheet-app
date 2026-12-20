## Context

The [offline design](../archive/2026-12-20-persist-timesheet-locally/design.md) stores project UUIDs, names, ARGB colours and positions in Room.
Allocations reference projects by UUID, but the UI embeds entire Project values in entries and Undo snapshots.
RoomDayStore currently resolves allocations and palette choices from the same list.
WorkingTimeline currently replaces the whole TimelineDay when any part of a snapshot changes, which loses Undo.

## Goals / Non-Goals

Let the user replace placeholder names with real projects, find them by familiar terms and retire them safely.
Keep all work available offline and preserve the timeline’s current date, zoom, scroll, palette placement and allocation Undo.
Defer permanent deletion, hierarchies, manual ordering, voice resolution and cross-device conflicts.

## Decisions

### Give project management its own screen

Use a labelled Projects action on the working timeline, separate from the Palette position switch.
Open a full-screen Compose list with Active and Inactive sections, search and Add project.
This keeps project taps available for assigning selected time and leaves room for larger text and the keyboard.
Keep the timeline mounted underneath, clear transient selections on entry and prevent simultaneous timeline gestures or unresolved writes.
Keep the manager reachable when the last project becomes inactive.

Use one form for name, labelled colour swatches and removable aliases, with explicit Save and Cancel.
Show the selected swatch using a check mark and accessible label.
Allow colour reuse so a finite swatch set never limits the number of projects.
Show full names in the manager and accessibility labels even if a timeline label must truncate.
Make activation a reversible action with a visible status.

### Distinguish names from aliases

Trim and collapse whitespace for display, then lowercase with Locale.ROOT for comparison.
Reject empty names and duplicate name keys across active and inactive projects so reactivation never creates a conflict.
Reject empty or redundant aliases on the same project.
Allow the same alias on different projects, including an alias matching another project’s name.
A search matches substrings of normalised names and aliases and returns each matching project once, grouped by status in palette order.
Show the matching alias where useful and require explicit selection.
A global uniqueness rule for nicknames would rule out useful shared client names.

### Keep identities stable

Use one UUID per project and resolve the current label and colour for every day.
This also corrects a misspelling on earlier work without rewriting allocations.
Store active status separately from position, assign new positions after the highest existing position including inactive rows and retain positions on reactivation.
Keep the full project lookup for resolving saved entries and derive active choices for both palettes and the allocation editor.
For an inactive assignment show the current project as inactive and allow keeping it or choosing an active replacement.

### Preserve completed work and Undo

Observe the project and alias tables alongside allocations in coherent reads.
Compare allocations by ID, project ID, endpoints and notes when deciding whether the day itself changed.
Rebind the current and previous entry lists to updated project metadata by UUID on a project-only refresh.
Keep Undo scoped to allocations so undoing a reassignment can restore a now-inactive project without reactivating it.
Use the retained prior snapshot for this exception.
Validate new and changed assignments against active IDs inside the transaction and reject a stale palette drop.
Continue permitting time and note corrections on an unchanged inactive assignment.

Serialise project writes with allocation writes.
Commit the project and its aliases together, compare the original project before updating and publish only committed data.
Retain the draft and proposed UUID across errors and retries.
Reconcile uncertain outcomes by rereading the UUID before retrying and report conflicts without overwriting newer edits.
Keep the manager out of the debug sample.

## Risks / Trade-offs

- A rename changes the label across all dates.
  Explain this in the form and offer Add project for genuinely new work.
- Long lists can interfere with scrolling and dragging.
  Exercise both palette positions with more projects than fit and a large system font.
- Deactivating every project leaves no assignment target.
  Show a link to Projects in the empty palette while retaining access to earlier entries.

## Migration Plan

Export Room schema 2 alongside version 1.
Add an active flag defaulting to true and a unique normalised name key populated from existing names.
Create a project alias table keyed by project UUID and normalised alias with the display value and a foreign key to projects.
Migrate in one transaction, keeping the allocation table and project identities intact.
Apply the same defaults and normalisation to the one-time seed on fresh installs.
Test an upgrade using the exported version 1 schema with populated days and verify that migration and fresh creation produce matching schemas.
On failure retain the original database and offer retry.
After a successful upgrade use a forward fix if needed because the old app cannot open version 2 safely.
Never clear the database to recover.
