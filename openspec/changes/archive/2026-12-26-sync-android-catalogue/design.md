## Context

The [proposal](proposal.md) builds on [Room 16 association](../../archive/2026-12-24-associate-android-catalogue/design.md) and the [conditional catalogue exchange](../../archive/2026-12-24-enable-mobile-catalogue-writes/design.md).
The Pixel has already demonstrated that zero queued edits can coexist with one missing project.
CataloguePlan currently protects whole edited records and PendingEdit can represent a ticket and booking in one save.

## Goals / Non-Goals

**Goals**

Make the complete slow-moving catalogue converge on demand, preserve offline work through interruption and explain exceptions after the pass.

**Non-goals**

Exclude a comparison screen, interactive field selection, activity transfer, web changes and scheduling.
Keep the independent Server timeline read-only.

## Decisions

### Use one Local action

Replace Refresh catalogue with **Sync** in TimelineHeader and reuse the existing progress, association and retry paths.
Label progress and outcomes as catalogue only and explain that outstanding bookings stay on this device.
A brief success message suffices for ordinary runs.
For overrides, blocked work or errors show a summary with optional details by key and reason.
Expose correction history offline from Local status, including the old phone value, web value, record and time.
Keep the two-row header and count of pending logical edits intact.
A mandatory diff would impose repeated decisions even though precedence is settled.

### Compare complete snapshots

Use MyCatalogueRequest for the entire authorised catalogue including inactive and unused records.
The small catalogue makes a complete read simpler than cursors.
Keep the last agreed values separate from the latest observation while edits remain unresolved.
Use a pure planner over agreed, working and server values keyed by record kind, canonical business key and verified generation.
Compare nullable fields explicitly and treat the ordered aliases as one value.

| Evidence | Decision |
| --- | --- |
| Unchanged on one side | Keep the other side's change |
| Identical edits | Converge once and record any superseded unsent intent separately from delivery |
| Disjoint field changes | Combine both and send only if the resulting record differs from the server |
| Incompatible edits to one field | Take the web value and retain the displaced value in history |
| New record on one side | Import or create when identity and ownership are unambiguous |
| Confirmed deletion versus edit | Prefer the web outcome when safe and retain displaced intent |
| Missing without a matching marker, recreated key, ambiguous parent or unsafe deletion | Preserve data and hold the affected dependency chain for review |

A missing agreed project is never inferred to be a local creation.
Require explicit local delete intent or a matching remote deletion marker.
Keep historical bookings and ticket links intact, preserve permanent ownership and handle retirement as an active flag change.
Never use last-write timestamps to determine precedence.

### Separate logical edits from delivery

Add Room records for command attempts, links to logical edit parts, terminal resolutions and displaced values.
Keep command UUIDs distinct from the logical save ID so the same save can have multiple dependencies and later activity work.
Use the existing pending before and after images, ordered edits and the accepted baseline to derive outstanding intent.
A command may cover several unsent changes to the same target, with explicit links back to each covered part.
Record a superseded intent as a resolution without fabricating a receipt.
Keep simulated deliveries isolated and quarantine ambiguous legacy states.
Preserve immutable dispatched commands through Undo and Redo and queue compensation behind them.
Invalidate stale undo snapshots that could overwrite a later correction while keeping unrelated history.

### Run a bounded pass

1. Admit one request from safe Local state and capture the current connection generation.
   Validate the complete response, binding, dataset, restore identity and revision evidence before sending anything.
   First association or exceptional recovery ends the pass without mutations.
   On a changed restore or regression, present the fresh comparison for explicit review and hold uncertain commands from the previous history.
   Never silently rebind a different owner or dataset.
2. With current Wicket permission, retry unresolved frozen requests against the same verified history before interpreting affected records.
   Without permission import eligible clean changes and keep outstanding uploads and uncertain targets pending.
   Re-read affected server state after replay if the original snapshot could be stale.
3. Compare against the latest committed Room state inside a guarded transaction.
   Save safe downloads, references, agreed evidence, resolutions and corrections consistently.
   Preserve edits made in flight and replan or defer changed targets before dispatch.
   Keep network calls outside transactions.
4. Publish clients before projects and tickets, including missing prerequisite commands for proven local parents.
   Use accepted parent generations and revisions and full ticket numbers.
   Default new clients to OPTIONAL unless explicitly configured and resolve missing policy before dispatch.
   Process safe deletions in reverse dependency order and hold in-use records.
5. Persist each exact CatalogueCommand and fresh UUID before sending through CatalogueWriteRequest.
   Recheck the connection and permission before dispatch and guard every commit against stale results.
   Store matching accepted receipts, resulting references and covered parts together without overwriting newer local work.
   A timeout or malformed reply leaves the original command frozen.
   A definitive conflict or rejection triggers review against fresh evidence and any corrected request gets a new UUID.
   Bound retries and defer further races to the next manual pass.
6. Verify changes after writes with a fresh complete snapshot and retain confirmed progress if this read fails.
   Report distinct record outcomes, remaining logical edits and unresolved records separately.
   A converged repeat generates no commands, correction duplicates or working changes.

## Risks / Trade-offs

- A mid-pass outage can leave some server operations committed.
  Use atomic local checkpoints, display partial progress and replay uncertain commands on the next authorised pass.
- Recovery after a restore can lack reliable evidence.
  Preserve pending work and require explicit review before using a new baseline, keeping ambiguous operations blocked.
- A web correction can displace valuable input.
  Retain both values locally across restart and let the user make a fresh deliberate edit.
- A queued activity can depend on catalogue work.
  Complete its ticket part once, leave the booking pending and allow independent work to continue.

## Migration Plan

Migrate Room 16 additively without resetting installation, associations, pending IDs or bookings.
Exercise recovery with disposable fixtures, then confirm the existing Pixel against the mini with read-only access first.
Use explicitly authorised test data and a Wicket grant for live writes.
Revoke the grant to suspend writes while retaining reads and pending state.
Keep the upgraded database for forward fixes and avoid destructive downgrade.
