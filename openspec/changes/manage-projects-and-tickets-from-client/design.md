## Context

Room 12 stores a project code alongside a name and a unique name key.
The [business key change](../archive/2026-12-23-simplify-timesheet-identity/design.md) made the code permanent.
The [earlier catalogue design](../archive/2026-12-21-refine-android-catalogue/design.md) opens tickets from a saved project.
Today `WorkingTimeline.saveTicket` and `TicketStore.changeTicket` require that project, even though the client owns the ticket.

## Goals / Non-Goals

Use codes consistently on Android and manage projects and tickets from a saved client offline.
Keep the existing Projects list, palette shortcuts, ticket picker and client name editor.
Leave the backend, GraphQL selection, shared models and Web unchanged.

## Decisions

### Use the code throughout the working app

Show a single required code on creation and make it read-only thereafter.
Use the code for search alongside description, palette labels, activity choices, timeline text, accessibility, errors and both totals views.
Keep the separate debug sample’s familiar labels.
Retain existing project names as compatibility data and initialise new names from the canonical code.
Preserve the original name during unrelated saves and in existing pending records.
A hidden name must never make an otherwise valid code fail local creation.

### Keep client details open across child actions

Show active projects in palette order for the saved client, including an empty state and **Add project**.
Keep the client directory’s existing counts and deletion checks across all projects.
Use the saved client as the fixed owner for creation from this page.
Keep client selection and inline client creation available from the general project editor.
Require saving a new client before offering child actions.

Retain the calling screen, unsaved client fields, any outer project draft and the nested editor state in the retained manager.
Avoid replacing the outer draft when opening a project from a client reached through the project picker.
Back and Cancel dismiss the innermost editor first.
A successful child save refreshes the lists and removal restrictions without submitting or discarding other drafts.
Check the saved client identity again during writes and preserve failed drafts for retry.

### Rank client tickets by recorded use

Show at most ten distinct tickets used on saved activities for the client across all dates, including inactive projects and unscheduled time.
Order by latest recorded local date and start time descending, placing unscheduled uses after timed uses on the same date.
Break ties by canonical ticket number ascending.
Use complete saved records including the displayed day, independently of the three recent suggestions in the activity picker.
Avoid per-ticket queries and include each exact number once.
Keep **View all** available even when no ticket has been used.

Reuse the searchable ticket directory and its create, inspect and protected delete actions.
Pass the committed client directly through the UI, sample store and Room transaction.
Retain global number checks, draft and history protections, refresh after changes and independent pending operations.

## Risks / Trade-offs

- A legacy name can equal another project’s code.
  Remove the unique name constraint locally while preserving code uniqueness and flag any server name conflicts for future sync work.
- A client can have no visible projects while still owning tickets or archived projects.
  Base removal eligibility on all committed references.
- A change in ticket usage can reorder rows while details are open.
  Retain selection by stable identity and revalidate before deletion.

## Migration Plan

Upgrade Room 12 to 13 in place to remove the unique project name index and retain the code index.
Keep the existing database filename, row IDs, aliases, client assignments, ticket membership, server references, bookings and queued payloads.
Export the schema and test a populated upgrade, restart and fresh install.
Use a disposable emulator for upgrade tests and avoid a destructive fallback.
