## Context

Android saves complete edits in Room, including stable ticket link IDs, without a server revision.
The Causeway WorkingDay owns timed and duration-only activities and versions them together.
The [proposal](proposal.md) gives both teams test cases they can run before integrating either application.

## Goals / Non-Goals

Agree the wire values, transaction boundaries and recovery rules and test the cost of changing what the editor reads.
Keep voice drafts and estimates local until committed.
Exclude live data, production deployments, schema migrations and changes to the Android or web UI.

## Decisions

### Exchange saved changes and maintain a local identity map

Publish v1 JSON examples, machine-checkable schemas and a deterministic reference model under contract/.
Use an authenticated owner scope for reads, writes, receipts and cursors, restricted to Dan for mobile.
Only expose the catalogue available to Dan and exclude other owners’ days even when a client is shared.
Use UUIDs for records and links and resolve days by owner and local date even when created independently.
Represent hours as exact two-place strings and start as a nullable wall-clock minute.
Retain unscheduled and out-of-grid data on the server when Android edits a visible interval.
Sending a whole phone snapshot could silently delete those records.

Match known starter clients and projects by stable fixture keys where available.
For legacy data match globally unique normalised client and project names separately and verify the original client UUID after mapping.
Require confirmation when provenance is missing or attributes disagree.
Block a project name collision across clients and keep dependent edits pending until the user chooses a compatible project or creates a distinctly named one.
Persist confirmed UUID mappings before uploading dependent edits.
Never merge arbitrary projects on name alone.
Resolve ticket races by canonical client ID and trimmed, locale-independent lowercase number, retaining the first spelling.
Map Android’s optional ticket title to Causeway’s summary and keep description separate.
Causeway currently constrains the stored number, so detect existing case variants before accepting a canonical UUID.
If multiple backend records match one Android key, surface the conflicting IDs and block dependent writes until resolved.
Return the canonical UUID and flag incompatible details for resolution.

### Validate the day and retry compatible changes

Per-entry versions alone miss overlapping inserts with distinct IDs.
Rejecting every stale day would also interrupt unrelated edits.
Use the day revision as the write guard, retaining base values for the affected records and dependencies.
On a stale revision, automatically reapply only if those inputs are unchanged and the resulting day and references remain valid.
Check the revision again at commit, including first creation of a day.
Compare client, project and ticket revisions independently.
Reject any attempt to replace an established project’s client, including edits from older Android versions with no links or bookings.
Return the original client reference and preserve the attempted changes for explicit resolution.
Use the project active flag for palette visibility and omit the legacy backend activity archive flag from reads and writes.
Never interpret that flag as deletion.
A conflict carries the attempted change, base and current values including any blocking intervals.
Keep both versions available until the user accepts the server state or submits a corrected edit against the latest revision.

### Keep receipts separate from incremental reads

Persist each logical edit with its local transaction and order dependencies from client through project and ticket to activity links.
A draft save that creates tickets and attaches them ships as one transaction.
Freeze the operation UUID and payload on first dispatch.
Store an owner-scoped receipt with each committed change and check it before checking stale versions.
Reject different content under a reused UUID.
Return the original outcome on replay without rolling a newer local revision back.
Never infer acceptance from a successful HTTP status, a partial response or a matching download.

Fetch ordered changes including deletion markers up to a fixed high-water mark using opaque continuation cursors.
Apply a complete page and its cursor together, retaining pending edits over the downloaded base.
On expiry rebuild the base from a consistent snapshot and replay pending work using the original receipts.
Keep receipts valid across snapshot resets.

### Count outstanding user edits

Count surviving durable operations across dates, including blocked and uncertain operations.
Allow consecutive unsent replacements of the same fields to collapse into one when no dependent operation intervenes.
An unsent create followed by its deletion cancels if nothing else depends on it.
Undo before dispatch restores the previous queue state and Redo reapplies the change.
After dispatch queue a compensating edit behind the original, since the server may have committed it.
Replace a conflict with its resolution in one step or remove it on explicit acceptance of server state.

### Preserve reconciliation work

Use an omitted link field for no change and an explicit list for complete membership, including an empty list.
Keep amounts on unchanged links and leave new links unallocated.
For duration or membership changes recheck the breakdown against the current owner increment and client policy.
Protect concurrent backend allocation changes from destructive edits by checking affected link versions.
A same-day move to another activity of the same client preserves the link UUID and its allocated hours, including an unset amount.
Reject duplicate destination links and recheck both activities atomically.
Incomplete DSP bookings can sync and remain blocked for export.

### Compare two local adapters

Share one fixture model between a real GraphQL executor and REST handlers with equivalent projections and an atomic boundary command.
Use loopback HTTP and a small Kotlin/JVM caller to exercise the same reads, errors and retries.
Keep trial dependencies isolated from both builds.
Compare a cold day read, opening details for one ticket and adding a field to the editor with equivalent caching and compression settings.
Record request counts, UTF-8 request and response body bytes, code and schema changes and expected Causeway integration work separately from measured results.
Require correct recovery on both paths before recommending either.
Prefer GraphQL if selection flexibility materially simplifies changes at acceptable cost, otherwise explain the REST recommendation or identify a remaining blocker.

## Risks / Trade-offs

- Long offline periods can invalidate cursors or accumulate receipts.
  Exercise snapshot recovery and document retention assumptions before production use.
- A fixture cannot establish production performance or Causeway authorisation behaviour.
  Record those limitations and require integration checks before enabling endpoints.
- Concurrent changes to one activity may need manual resolution even for different fields.
  Start with conservative checks to prevent losing reconciled work.

## Causeway viewer comparison

Keep the custom adapter trial as a baseline.
Load the built-in viewers in an opt-in Maven test module using the existing application, security realm and EclipseLink mappings with isolated in-memory databases.
Use SIMPLE_AND_RICH for Simple queries and RICH_AND_SIMPLE for Rich queries in separate contexts.
The SIMPLE_ONLY trial failed schema generation on Causeway 4.0.0-M2 because its action referenced a missing Rich input type.
Both combined modes generate Rich input and result types for the boundary mutation.
Keep the two read comparisons distinct and describe the shared mutation shape explicitly.
Use real HTTP and follow the generated API for reads, notes, details and shared boundary changes.
Record any missing concurrency or replay guarantees explicitly and compare payloads, client effort and bespoke server code before recommending a direction.
