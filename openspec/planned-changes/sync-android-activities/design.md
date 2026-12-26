## Context

The [proposal](proposal.md) connects the 24b Room queue to the [day exchange](../../../contract/README.md) and [private catalogue](../../../contract/catalogue.md).
Use the [24d.2a operations, shared comparison and receipt codecs](../../changes/archive/2026-12-24-sync-timesheet-activities/design.md).
PendingEdit stores before and after maps including mixed activity and ticket saves.
A weekly absence cannot establish deletion, and a later web edit can arrive before a phone learns that its earlier upload committed.

## Goals / Non-Goals

Deliver repeatable manual sync for the verified owner across all dates, including existing offline bookings, without changing the meaning of Server preview or normal editing.
Keep reporting warnings, unresolved work and local persistence status separate.
Leave scheduling, general multi-device collaboration, cross-owner moves and overlap editor layout outside this change.

## Decisions

### Reuse catalogue sync

Extend the confirmed association from 24d.1d.1 and the [manual catalogue sync](../sync-android-edits/proposal.md#24d1d2-complete-bidirectional-catalogue-sync) from 24d.1d.2.
Reuse the delivery tracker, correction history and result summary for activity UUIDs, intervals and paired adjustments.
Keep distinct overlapping activities and apply web precedence only to incompatible edits on the same activity or paired unit.

One tap runs the full catalogue pass and eligible activity work.
Identify which parts of the sync completed.
With activity writes disabled, permit activity reads, retain outstanding bookings and continue authorised catalogue work.
Server refresh remains independent and read-only.

### Download and recovery

Scope cursors, stored baselines and operations to the verified origin, owner, dataset and restore UUIDs.
Abort on changed association, unsupported booking rules or stale connection generation.
Require reviewed recovery before reusing offline work after replacement or restore, even on the same host.

Validate each page before advancing Room.
Stage remote day values, markers, unresolved dependencies and successor cursor atomically, keeping the agreed comparison base separate from the newest download.
Ignore duplicates, reject gaps and never regress a newer receipt or apply a page to another connection.
On snapshot replacement preserve pending payloads, before images, history and unconfirmed rows.
Resolve missing references against the latest catalogue before exposing a day and treat unexplained absence as unresolved.

### Manual pass and recovery

1. Verify continuity through 24d.1d.1 before any dispatch.
   During first association or exceptional recovery, preserve outstanding deliveries and finish the review without uploading.
   During routine sync retry authorised frozen requests through 24d.1d.2 before interpreting later activity downloads.
   Recover the accepted result as the base for any later dependent edit without rewinding a newer downloaded state.
2. Pull the snapshot or bounded pages and compare with local state inside a guarded Room transaction.
   Preserve edits made during network calls and defer replacing an open draft.
   Prevent stale Undo or Redo from overwriting downloaded corrections.
3. Publish needed clients, projects and tickets through 24d.1d before dependent activities.
   Defer catalogue deletions until references have been released.
   Extend the existing logical edit in the 24d.1d.2 tracker with a stable command ID for each outstanding activity part.
   If the ticket succeeded before upgrade, retain its accepted generation and revision and resume only the booking.
   Use the same retry, dependency and counting rules across both command types.
   A catalogue receipt alone cannot retire the activity.
4. Freeze exact requests before sending.
   Only a complete matching accepted receipt acknowledges delivery.
   Record automatic web decisions durably as resolutions, separate from acknowledgements.
   Preserve original and winning values, UUID, date, operation, reason and affected units in inspectable Local history.
   On a frozen conflict recompare and give any surviving replacement a fresh operation UUID linked to the original.
   Keep unresolved structural failures counted and skip only dependent work.
5. Pull a final bounded pass and show delivered, overridden, unresolved and reporting outcomes separately.
   An unchanged repeat creates no operations, history, day revisions or duplicates.

## Risks / Trade-offs

- Catalogue changes can race activity delivery.
  Recheck generations and ownership at commit and refresh blocked references without silently linking a recreated key.
- Automatic precedence can hide phone input.
  Keep the before and after values accessible after restart and require a deliberate fresh edit to reapply a correction.

## Migration Plan

Upgrade Android additively after 24d.1d.2, preserving unsent edits and isolating legacy simulated deliveries for review.
After 24c.7e, rehearse the shared overlap fixture in both editors with disposable data before granting activity writes explicitly.
Revoke activity writes to stop booking uploads while retaining local work, reads and separately authorised catalogue delivery.
