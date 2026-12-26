## Context

The [proposal](proposal.md) extends the existing Client page, which already delegates Invoicing Periods to a service.
Projects owns creation rules, ticket deletion and catalogue deletion markers.
Project.delete(boolean) currently permits removing every dependent activity before deleting the project.
The [mobile catalogue design](../archive/2026-12-24-enable-mobile-catalogue-writes/design.md) already rejects in-use records and uses generation-specific deletion evidence.

## Goals / Non-Goals

Give operators one place to manage a client's catalogue and make project deletion incapable of deleting bookings.
Preserve imports, mobile permissions, the owner deletion action and the existing period workflow.
Leave project reassignment, bulk deletion, new mobile commands and catalogue reconciliation outside this change.

## Decisions

### Delegate from Client to the existing catalogue service

Expose derived project and ticket collections through client-scoped queries, ordered by project code and ticket number.
Include inactive projects so operators can inspect or reactivate them.
Use the same service and validation paths as global creation, including optional code generation, colour defaults, aliases and numeric ticket prefix expansion.
Avoid adding parent-owned persistence collections that could duplicate relationships or introduce orphan removal.
Bind the client from the open object and check permanent ownership and current record identity on invocation even if the chooser was filtered.
A stale selection must never target a replacement ticket with the same number.

### Keep actions next to their collections

Use Causeway layouts for Projects, Tickets and Invoicing Periods tabs with collection actions that return to the client and refresh the relevant list.
Keep global navigation and link the existing deleteTicket service action once in the ticket menu section.
Explicitly place code before name in each Identity fieldset so it cannot fall into Reporting or Presentation.
Keep UUID in Metadata.

### Remove the destructive project action signature

Replace Project.delete(boolean) with a confirmed parameterless action and remove the conditional parameter, validation hooks and loop removing activities.
Use one guarded deletion path for both Wicket entry points.
Check for any persisted activity referencing the project across all owners and dates, including inactive projects.
Explain the block and offer the existing deactivation action on Project.
Recheck at execution and retain the database foreign key as a final guard against concurrent booking creation.
A failure must roll back the deletion marker and retired code reservation along with the attempted removal.
On success record the original generation and parent and reserve the project code in the same transaction.
Reuse Projects.deleteTicket with its existing lock and reference recheck.
Keep the mobile command's existing in-use rejection and verify parity with Wicket.
Hiding the checkbox alone would leave the destructive Java and generated action paths available.

## Risks / Trade-offs

- A booking or ticket link appears after confirmation opens → test concurrent attachment and deletion and ensure no dangling reference or false deletion marker survives.
- Generated actions expose new catalogue operations → refresh the [application schema](../../../contract/graphql/README.md) and [trial snapshot](../../../contract/graphql-trial/README.md) separately and verify operation allowlists and client builds.
- Existing administration tests couple project and owner deletion → separate their fixtures so owner deletion retains its own coverage.

## Migration Plan

Deploy the backend and reviewed schema snapshots together.
Direct callers must drop the project cascade argument.
No database migration or catalogue reset is needed.
Rolling back the application would restore the old destructive action, so avoid project deletion on an older release.

## Open Questions

None blocking.
