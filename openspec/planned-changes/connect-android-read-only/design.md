## Context

The [shared library](../../specs/shared-week-dtos/spec.md) owns the approved operation and validates the original response bytes.
Android’s `previewWeek` assigns temporary local UUIDs on every read.
The offline editor includes active Room server references when serialising pending changes.
Writing tentative matches there could change replay behaviour before any upload.

## Goals / Non-Goals

Let Dan inspect a remote week and confirm identity matches while retaining full offline editing.
Keep authentication work on the server in 24c.6.
Exclude owner selection, automatic background reads, timesheet writes, conflict resolution and acceptance of remote records.

## Decisions

### Develop against an Android session interface

Expose connection state, the authenticated Dan UUID, sign-in, sign-out and an authorised weekly read returning original bytes.
Inject a test implementation with the [contract fixtures](../../../contract/graphql/samples/) and controllable delays and failures.
Keep fixtures and credentials out of production builds.
The UI and comparison logic can proceed without an endpoint or a specific token format.

### Integrate the agreed 24c.6 contract

Before wiring live requests, confirm the service address and allowed origins, sign-in exchange, trusted Dan identity, credential lifetime and storage, expiry and revocation responses, and logout semantics with the backend change.
Record the agreed details or link the published contract here when available.
Use HTTPS with normal certificate verification for live connections and keep credentials out of URLs, logs, backups and saved UI state.
Do not reuse browser credentials or fall back to a demo identity.
Changing the server or signing out clears local session access and preview state even if remote logout fails.
Report any unconfirmed remote revocation.

### Keep the remote week separate

Open a labelled server preview from the existing app without replacing the working timeline.
Select a local calendar week and derive its Monday independently of the response.
Build the approved request with `WeekRequest.body()` and pass the unmodified response bytes, trusted UUID and Monday to `previewWeek`.
Publish only a complete result for the current server, session, week and request generation.
Clear obsolete results on a new request and ignore late replies even if cancellation fails.
Keep preview state in memory and offer retry or return to offline work on failure.

### Review identity without changing the pending base

Use the [sync contract](../../specs/timesheet-sync-contract/spec.md) to compare stable server IDs and revisions through the preview references.
Use the local client and project keys for starter candidates and client-scoped normalised ticket numbers for ticket candidates.
Keep permanent ownership and existing mappings authoritative.
Never infer activity or link equality from overlapping times or similar notes.
Present older local records separately from queued effects, including pending deletions, without counting the same record as a new upload twice.

Persist only explicit confirmations in a separate app-private store scoped by server, owner, record kind and both stable IDs.
Enforce one-to-one associations and recheck both sides for stale or conflicting data before confirmation and on subsequent reads.
Never use temporary preview UUIDs or publish these decisions to the live Room base during 24c.7.
Leave missing, incompatible and ambiguous records unresolved for review.
A weekly omission is insufficient evidence of deletion.

## Risks / Trade-offs

- The fixture implementation can drift from the server.
  Require a live session test against 24c.6 before completing the change.
- The phone may change during comparison.
  Invalidate stale decisions and recalculate against current local records before saving.
- Preview values could be mistaken for a backup.
  Label the preview as read-only and continue to explain that local edits remain on the device.
