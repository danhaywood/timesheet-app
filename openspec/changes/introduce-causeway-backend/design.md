## Context

The [preview](../archive/2026-12-20-scaffold-compose-web/design.md) uses a fixed project enum, integer minute offsets and a sample calendar.
The [backend](../archive/2026-12-21-refine-owner-booking-rules/design.md) stores exact seconds, supports unscheduled work and already validates changes in Wicket.
The [viewer trial](../../../contract/causeway-trial.md) found that a generated boundary action could overwrite a later edit on replay and that its metadata version was null.
The [proposal](proposal.md) brings these pieces together for one online operator.

## Goals / Non-Goals

Make the weekly editor and Wicket agree after a save and refresh, including across restarts in a deployed installation.
Keep the sample preview runnable independently.
Leave catalogue maintenance and allocation amounts in Wicket.
Defer imports, reconciliation sliders, ticket transfers, mobile provisioning, incremental feeds and offline queues to their roadmap activities.

## Decisions

### Separate sample and connected entry points

Use a common Kotlin week model with a sample provider and a GraphQL provider.
Keep the current Gradle preview task and port 8123 for sample data.
Serve the connected Wasm distribution under /timesheet/ on the application origin alongside /wicket/ and the protected GraphQL route.
Give Wicket an editor link and the editor a return link.
Avoid embedding credentials or enabling cross-origin requests for the development server.
Treat failed loads as errors and never substitute samples for private data.

### Read a complete week without creating days

Use the simple query root in SIMPLE_AND_RICH on the pinned Causeway version because SIMPLE_ONLY failed in the trial.
Expose a read-only projection for one authorised owner and local Monday with seven dates, explicit revisions, owner rule, exact durations, nullable starts, project references, links, allocation amounts and readiness.
Read existing days without calling the creating openDay action.
Use revision zero for an absent day and distinguish absence from a persisted revision-zero day.
Load the authorised owner choices, palette and historical project labels by UUID and request eligible tickets by client when editing.
Return only fields needed for display and concurrency checks.
Use day-local offsets and exact integer seconds for the web projection, preserving the [mobile contract](../../../contract/README.md) separately.
Render times from 00:00 through 24:00 on a scrollable shared axis with a separate unscheduled area.
Sum exact durations before formatting each total.
Discard late responses after a change of owner or week.

### Edit through the same domain operations

Open a form from a day or activity with keyboard-accessible create, correct, boundary, delete, save and cancel controls.
Use decimal increments for Dan and Seb and minute endpoints or unscheduled minutes for Andi.
Select an active project on creation and keep the existing project on correction, as in Wicket.
Allow selecting existing tickets across the project's client and creating a ticket by number in the same save.
Refresh the affected week and readiness after confirmation.
Retain the draft on validation or conflict and require an explicit choice before navigation discards unsaved input.
Use refresh for changes made in another session, avoiding a live subscription dependency.

### Make each save a single command

Expose generated mutations for a narrow application service that delegates to the existing working-day operations.
Do not chain independent viewer calls for ticket creation, membership changes or adjacent activities.
Send the owner, local date, operation UUID, expected day and dependency revisions, affected IDs and original touched values with the requested patch.
Retain server-side revision evidence for touched inputs so stale comparisons do not rely on untrusted client assertions.
Include changes made through Wicket in that evidence.
Check scope first, then look up the owner-scoped operation receipt before comparing revisions.
Bind the UUID to the canonical request and reject changed content.
Reapply only independent stale changes and validate the complete resulting day against current data.
Use the existing unique owner/date constraint and optimistic locking, rechecking competing first writes or commit races in a fresh transaction.
Persist the accepted edit, revision and receipt together or persist a stable conflict receipt with no booking changes.
Return explicit status, operation ID and revision or base, attempted and current conflict values.
On a missing or partial reply keep the identical command available for retry.
A corrected submission uses a new UUID after a fresh read.

### Restrict the generated viewer

Use an authenticated operator session with server-side owner permissions, including the existing operator's multi-owner access.
Keep mobile's Dan-only scope separate.
Never copy the trial's fallback user into runtime configuration.
Allow only the required operations and fields at the server, including nested paths, and block unrestricted entity access and raw mutations through both generated schema styles.
Verify access through actual HTTP calls before enabling the editor.
If generated exposure cannot be constrained, keep the route closed pending a reviewed design change.
Require same-origin request protection on mutations, expire session access on logout and clear private state on authentication loss.

## Risks / Trade-offs

- A rounded hour value can change an interval when edited.
  Populate forms from exact values and test notes-only saves, midnight and Andi's 215 minutes.
- A stale response could display the wrong owner's work.
  Key requests by scope and generation and clear data when the scope changes.
- A generated schema change may invalidate the client.
  Exercise the actual query selections and mutations against the pinned viewer during verification.

## Migration Plan

Keep disposable H2 and the existing fixtures for local use.
For a single VPS instance, propose file-backed H2 on a private persistent volume with explicit schema setup, backup and restore instructions.
Keep the database and credentials outside the web root and reject demo credentials and seed data in production.
Put the loopback service behind an HTTPS reverse proxy, forwarding only intended routes with secure session cookies.
Test a production-like restart and receipt replay locally with a temporary data directory.
Back up before rollout and document how to disable the editor and restore a matching application and database together.
Live deployment requires separate instructions from the operator.
