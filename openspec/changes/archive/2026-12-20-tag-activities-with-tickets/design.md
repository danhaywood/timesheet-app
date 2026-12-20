## Context

[Activity 12](proposal.md) builds on the [Android editor and two-way history](../2026-12-20-refine-android-editor/design.md).
Android calls a timed activity an allocation.
The backend also uses allocation to mean assigning some of an activity’s hours to a ticket.
This change records which tickets the activity concerns and leaves their hour amounts unset.

## Goals / Non-Goals

Make an existing ticket a one-tap choice and keep the no-ticket path as fast as it is today.
Support Dan’s timed quarter-hours offline, including days with incomplete DSP work items.
Leave owner management, duration-only bookings, subcontractor imports, export policy, ticket transfers, sync transport and archive flags to their roadmap changes.

## Decisions

### Use the client as the namespace

Give each ticket a UUID, client UUID, trimmed display number, matching key, optional title and optional description.
Use locale-independent lowercase after trimming outer whitespace for the matching key.
Keep internal characters unchanged and retain the first saved spelling.
This avoids accidental duplicates from keyboard capitalisation without conflating WI#0012 and WI#12.
Do not infer ownership from a prefix, client name, project alias or note.
Derive eligibility from the draft project’s client UUID.
No per-project sharing switch is needed.
Treat the number and client as immutable in this release.

### Offer one-tap reuse before search

Add a compact Tickets section between Project and Description.
Show attached chips and up to three recent eligible suggestions without focusing a text input.
Rank distinct tickets by latest linked activity date and start time across saved days, then by matching key.
Exclude selected tickets and recompute on project changes.
An explicit Add ticket action opens a scrollable search within the editor.
Search the entire client catalogue by number or title, including tickets whose last link was removed.
Offer an existing exact match before creation and keep multiple selections possible.
A ticket chip opens optional details and has a separate labelled remove action.
Mark title and description as shared across this client’s activities.
Keep full chip names reachable with large text and preserve the visible time summary and editor actions.
Show numbers on cards only in spare space after the existing project, time and note content.

### Keep catalogue edits separate from activity history

Stage new ticket UUIDs, detail edits and selected IDs in the activity draft through rotation.
Only persist changes for tickets still selected at Save.
Cancel, Delete and abandoning a draft cannot create orphan tickets or publish shared edits.
Persist selected detail changes and activity changes together.
Undo and Redo restore the activity’s link set along with its other fields.
Shared catalogue records and details survive unlinking, Undo and activity deletion, so edits to one activity cannot roll back details used by another.
A details-only save is catalogue maintenance and leaves both stacks intact.
Use IDs in history snapshots and resolve current display details from the catalogue.

### Protect client boundaries

Changing from TDA1 to TDA2 preserves DSP chips.
Changing to an ECP project keeps incompatible chips visibly marked until removed or the original client is restored.
Never silently discard, copy or relink a number across clients.
For a legacy project without a client, allow ordinary editing and explain how to enable tickets.
An inactive project with a client can still have its own activities corrected.

Changing the client of a project affects every date.
Block that change while any saved activity for the project has tickets, checking all dates in the write transaction.
Also block it while a retained Undo or Redo snapshot would restore an incompatible link.
Explain when switching days would clear the remaining session-only dependency.
Allow other project changes and ordinary reassignment of untagged projects.
Protect clients with retained tickets from deletion even if no projects remain.
Explicit ticket retirement or transfer between clients is outside this change.

### Preserve complete saves and totals

Upgrade Room from version 5 to 6 with a ticket table and a link table.
Enforce uniqueness on client UUID and matching key, and on the activity UUID and ticket UUID pair.
Give each link its own stable UUID for future reconciliation and retain it on unchanged associations and history restoration.
Index reverse lookups and enforce foreign keys, cascading only the activity’s links on activity deletion.
Validate the project and ticket clients again inside the same transaction as the day write.
Read the day and links consistently and observe catalogue updates independently of allocation history.
Use the existing before-state checks and compare all intended writes on uncertain acknowledgements.
Reject stale catalogue conflicts with a recoverable explanation and preserve draft input for correction.
Keep duration queries over allocations independent of the many-to-many join.

### Backend handoff

| Roadmap item | Boundary |
| --- | --- |
| [15b – Domain](../../../planned-changes/establish-timesheet-domain/proposal.md) | Map Android ticket and link IDs to Ticket and ActivityTicket with no assigned hours. |
| [15c – Hour allocation](../../../planned-changes/allocate-ticket-hours/proposal.md) and [16b – Reconciliation](../../../planned-changes/reconcile-activity-tickets/proposal.md) | DSP accepts missing or infeasible links during capture and checks increments before export. |
| [17a – ECP reporting](../../../planned-changes/export-ecp-pivot-chart/proposal.md) | ECP activity codes remain projects and ticket count has no effect on hours. |
| [14 – Sync contract](../../../planned-changes/define-timesheet-sync-contract/proposal.md) and [17 – Sync](../../../planned-changes/synchronise-timesheets/proposal.md) | Resolve independently created UUIDs, distinguish an explicit unlink from omitted data and preserve backend amounts or flag them for review. |

## Risks / Trade-offs

- A shared title change affects every linked activity.
  Label its scope at edit time and verify that activity notes remain independent.
- A large catalogue can crowd the editor.
  Limit visible recents, keep search results scrollable and verify the Pixel with the keyboard open.
- Case-insensitive matching and the client-change guard are proposed Android defaults.
  Confirm compatibility with Causeway before exchanging data.

## Migration Plan

Export the version 6 schema and exercise both a populated version 5 upgrade and earlier supported paths.
Create empty ticket tables without parsing legacy notes or seeding working data.
Keep the original debug sample usable without clients and use the client sample for isolated ticket trials.
Test upgrades on disposable database copies and retain the pre-upgrade copy for rollback tests.
Avoid a destructive fallback on real installations.
