# Synchronize mobile and web edits

[Roadmap](../README.md) · Activities 24a–24e

## Why

Offline edits need to reach the server reliably while the phone remains usable.

## Delivery order

24a and 24b work entirely offline and can proceed alongside backend activities 19–23.
The connected stages build on the [web API](../../specs/timesheet-web-api/spec.md) and [sync contract](../../specs/timesheet-sync-contract/spec.md).

- 24a — [Align Android catalogue rules with Causeway](../../changes/archive/2026-12-21-align-android-catalogue/proposal.md) (completed 2026-12-21)
  - Before 24b — [Refine Android project and ticket editing](../../changes/archive/2026-12-21-refine-android-catalogue/proposal.md) (completed 2026-12-21)
- 24b — [Track pending edits and show the count](../../changes/archive/2026-12-21-track-pending-edits/proposal.md) (completed 2026-12-21)
  - Before 24c — [Set a default ticket prefix per client](../../changes/archive/2026-12-21-default-client-ticket-prefix/proposal.md) (completed 2026-12-21)
  - Before 24c — [Double-tap a palette project to edit it](../../changes/archive/2026-12-21-double-tap-project-edit/proposal.md) (completed 2026-12-21)
- **24c.1** [Align the four timesheet domain models](../../changes/archive/2026-12-21-align-timesheet-domain-models/proposal.md) on `main` (completed 2026-12-21)
- **Before 24c.2** [Explore a typed GraphQL week and generated Kotlin models](../../changes/archive/2026-12-22-explore-typed-graphql-week/proposal.md) on `backend` (completed 2026-12-22)
- **24c.2** [Expose the typed Causeway week and export its schema](../../changes/archive/2026-12-22-align-causeway-timesheet-domain/proposal.md) on `backend` (completed 2026-12-22)
- **24c.3** [Generate shared Kotlin read models with Apollo](../../changes/archive/2026-12-22-introduce-shared-kotlin-dtos/proposal.md) on `main` (completed 2026-12-22)
- **24c.4** [Adopt generated read models in Compose Web](../../changes/archive/2026-12-22-adopt-shared-dtos-in-web/proposal.md) on `backend` (completed 2026-12-22)
- **24c.5** [Align Android storage and editing with the contract](../../changes/archive/2026-12-22-align-android-timesheet-domain/proposal.md) on `main` (completed 2026-12-22)
- **24c.5a** [Simplify timesheet identity and ticket capture](../../changes/archive/2026-12-23-simplify-timesheet-identity/proposal.md) on `backend` (completed 2026-12-23)
- **24c.5b** [Manage projects and tickets from the Android client page](../../changes/archive/2026-12-23-manage-projects-and-tickets-from-client/proposal.md) on `main` (completed 2026-12-23)
- **24c.6** [Introduce owner-scoped mobile authentication](../../changes/archive/2026-12-23-introduce-mobile-authentication/proposal.md) on `backend` (completed 2026-12-23)
- **24c.6a** [Make all clients available to authenticated mobile reads by default](../../changes/archive/2026-12-23-simplify-mobile-access/proposal.md) on `backend` (completed 2026-12-23)
- **24c.7a** [Check the Android connection to the backend](../../changes/archive/2026-12-23-connect-android-to-backend/proposal.md) (completed 2026-12-23)
- **24c.7b** [Preview a read-only server week on Android](../../changes/preview-android-server-week/proposal.md) (active proposal)
- **24c.7c** Compare local and server records before the first sync
- 24d — [Upload edits and synchronise incremental changes](../sync-android-edits/proposal.md)
- 24e — [Resolve conflicts and synchronise in the background](../resolve-sync-conflicts/proposal.md)

The [trial results](../../../contract/graphql-trial/README.md) support generated read models and explicit write commands.
24c.2 publishes the database-backed query, reviewed schema and example responses consumed by 24c.3.
After 24c.3, Compose Web adoption (24c.4) and Android alignment (24c.5) can proceed in parallel.
Mobile authentication (24c.6) adds a read-only MyWeek operation for Dan through Tailscale Serve.
24c.7a verifies the connection and owner using the 24c.6 mobile contract.
Revisit the [deferred preview draft](../connect-android-read-only/proposal.md) for 24c.7c using the 24c.5a business keys and ticket membership.
Uploads remain in 24d.

## End-to-end scope

Implement incremental project and allocation synchronization, including deletions and safe retries.
Evaluate WorkManager for background reconciliation.
Surface conflicts for explicit resolution while keeping local editing available.

Synchronise [clients](../../changes/archive/2026-12-20-manage-clients/proposal.md) and preserve the required client reference on creation and all subsequent edits.
Preserve permanent client ownership through catalogue reconciliation.
Synchronise Dan's [client-scoped ticket tags](../../changes/archive/2026-12-20-tag-activities-with-tickets/proposal.md), available ticket details and activity links.
Apply changes to a project’s active status to the palette while preserving all historical activities and totals.
Preserve backend reconciliation work when uploading mobile edits under the agreed contract.
Keep subcontractors' time off the Android timeline.
Verify that removing the final tag leaves the activity intact on both devices.
Keep each activity edit and its tag changes together during retries and reconciliation.

### Show edits awaiting sync

Show an accessible count of locally committed edits awaiting server acknowledgement across all dates.
Use GraphQL Simple and the durable pending changes defined by the [sync contract](../../specs/timesheet-sync-contract/spec.md).
Require operation receipts and revision checks so a retry cannot overwrite a later web edit.
Keep the count distinct from local saving and error indicators.
Include deletions and count a shared boundary adjustment once, even though it changes two entries.
Exclude drafts, failed local writes and duplicate delivery attempts.
Keep unresolved conflicts visible and pending until resolved.
Refresh the count after restart, reconciliation, Undo, Redo and acknowledgements.

## Demonstration

Edit offline on the phone and independently on the web.
Reconnect, interrupt and retry sync.
Resolve an overlap, verify both views converge, then repeat sync and check that nothing changes.

Deactivate TDA1 on the web and sync the phone.
Verify TDA1 disappears from the palette while its saved time, tickets and totals remain unchanged.
Reactivate TDA1 and check that it returns to its original position after sync.

Starting from a fully synced day, move one shared boundary and delete an unrelated entry on another date while offline.
Verify two pending edits after restarting and after a failed retry.
Acknowledge the first edit twice and verify one remains.
Resolve and acknowledge the remaining edit and verify zero pending.
