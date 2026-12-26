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
- **24c.7b** [Preview a read-only server week on Android](../../changes/archive/2026-12-24-preview-android-server-week/proposal.md) (completed 2026-12-24)
- **24c.7c** [Define owner time rules, activity origin and overlap reporting](../../changes/archive/2026-12-24-define-activity-recording-rules/proposal.md) (completed 2026-12-24)
- **24c.7d** [Display and correct overlaps on Android](../../changes/archive/2026-12-24-show-android-overlaps/proposal.md) (completed 2026-12-24)
- **24c.7e** [Display and correct overlaps in the web editor](../../changes/archive/2026-12-26-show-web-overlaps/proposal.md) (archived, both editors must pass the 24d.2b rehearsal before uploads)
- **24d.1** [Establish a clean baseline and replicate the full catalogue](../sync-android-edits/proposal.md#24d1-baseline-and-catalogue)
  - **24d.1a** [First launch and baseline](../../changes/archive/2026-12-24-bootstrap-android-catalogue/proposal.md) (completed 2026-12-24)
  - **24d.1b** [Manual catalogue refresh](../../changes/archive/2026-12-24-refresh-android-catalogue/proposal.md) (completed 2026-12-24)
  - **24d.1c** [Catalogue writes and dataset identity](../../changes/archive/2026-12-24-enable-mobile-catalogue-writes/proposal.md) (completed 2026-12-24)
  - **24d.1d** [Bidirectional catalogue sync](../sync-android-edits/proposal.md#24d1d-bidirectional-catalogue-sync)
    - **24d.1d.1** [Identity and association](../sync-android-edits/proposal.md#24d1d1-identity-and-association)
    - **24d.1d.2** [Read-only comparison](../sync-android-edits/proposal.md#24d1d2-read-only-comparison)
    - **24d.1d.3** [Durable delivery](../sync-android-edits/proposal.md#24d1d3-durable-delivery)
    - **24d.1d.4** [Bidirectional reconciliation](../sync-android-edits/proposal.md#24d1d4-bidirectional-reconciliation)
    - **24d.1d.5** [Sync experience and recovery](../sync-android-edits/proposal.md#24d1d5-sync-experience-and-recovery)
- **24d.2a** [Activity replication and shared comparison](../../changes/archive/2026-12-24-sync-timesheet-activities/proposal.md) (archived on backend)
- **24d.2b** [Android activity sync and end-to-end acceptance](../sync-android-activities/proposal.md) on `frontend` after 24d.1d.5
- **24e** [Run background sync and recover interrupted work](../resolve-sync-conflicts/proposal.md)

The [trial results](../../../contract/graphql-trial/README.md) support generated read models and explicit write commands.
24c.2 publishes the database-backed query, reviewed schema and example responses consumed by 24c.3.
After 24c.3, Compose Web adoption (24c.4) and Android alignment (24c.5) can proceed in parallel.
Mobile authentication (24c.6) adds a read-only MyWeek operation for Dan through Tailscale Serve.
24c.7a verifies the connection and owner using the 24c.6 mobile contract.
The [earlier comparison draft](../connect-android-read-only/proposal.md) is superseded.
Require connection on first launch before recording real work, then open Local directly and allow unrestricted offline use even after disconnecting.
Bootstrap from the backend catalogue and download the full authorised catalogue on every manual or background sync.
Compare each snapshot with the last agreed values and local edits.
Incremental pages and cursors apply to activities in 24d.2a and are consumed by Android in 24d.2b.
24c.7c established the shared placement and overlap rules.
24c.7d completed the Android timeline changes on 24 December 2026.
Catalogue uploads in 24d.1d can proceed independently of web overlap editing.
Complete 24c.7e and exercise both editors with overlapping fixtures before enabling activity uploads in 24d.2b.

## End-to-end scope

Dan primarily captures work offline on Android and makes occasional corrections on the web.
Keep creation origin immutable even when the other application corrects the activity.
Use the last shared state to merge compatible edits and prefer the web correction for incompatible changes to the same data.
Retain both distinct activities when their times clash.
A day can be fully synchronised while still needing attention before final reporting.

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
Count a mixed ticket and activity edit once, even when several server commands are required.
Keep it pending until every part has been acknowledged or explicitly resolved.
Keep operations blocked by structural errors visible and pending.
Show reporting issues separately from the pending count.
Refresh the count after restart, reconciliation, Undo, Redo and acknowledgements.

## Demonstration

Edit offline on the phone and independently on the web.
Reconnect, interrupt and retry sync.
Verify that both views converge with an overlap, zero pending edits and a reporting warning.
Correct the overlap, synchronise again and verify that a further pass changes nothing.

Deactivate TDA1 on the web and sync the phone.
Verify TDA1 disappears from the palette while its saved time, tickets and totals remain unchanged.
Reactivate TDA1 and check that it returns to its original position after sync.

Starting from a fully synced day, move one shared boundary and delete an unrelated entry on another date while offline.
Verify two pending edits after restarting and after a failed retry.
Acknowledge the first edit twice and verify one remains.
Resolve and acknowledge the remaining edit and verify zero pending.
