## Context

The [proposal](proposal.md) combines scheduling, status and recovery in one Android release.
BackendConnection currently runs CatalogueSync.exchange from a screen scope with a connection mutex and an editor safety check.
ActivitySync already handles cursors and frozen requests, but its retry exclusions and much of SyncReport disappear at the end of the pass.
Room 18 holds logical saves, command attempts, receipts, comparison evidence and correction history.
The Pixel demonstrated zero pending edits alongside a missing BA-M-ESTUIX project.

## Goals / Non-Goals

Make committed phone edits available promptly and pull occasional web corrections while preserving offline work.
Give every background failure a durable, actionable explanation without interrupting the timeline.
Exclude backend changes, precise alarms, automatic setup, force upload and explicit catalogue reassociation.

## Decisions

### Share the exchange

Extract a process-wide coordinator used by the foreground and a same-process WorkManager worker.
Keep screen navigation and dialogs in the UI adapter and make the exchange runnable without an Activity.
Serialize passes, join concurrent manual callers and recheck for later saves before releasing ownership.
Keep Room transactions short and never hold one across network I/O.
Use the existing catalogue-first exchange, frozen receipts, activity pages, paired adjustments, web precedence and deferred deletions.
Separate schedulers running their own exchanges could race command selection or overwrite the latest status.

Bind requests and results to the saved origin, owner, dataset, restore identity and durable connection generation.
Invalidate the generation on disconnect or replacement, including reconnecting to the same address.
Check it before dispatch and before committing results, coordinating invalidation with database writes.
A server-side commit with a lost response remains uncertain under its original identity.
Require explicit association or recovery where continuity cannot be proven.

### Schedule around committed work

Record a change sequence and due time with each successful local save, including Undo and Redo.
A new save moves the quiet deadline to 30 seconds later.
Exclude inbound writes, queue bookkeeping and draft changes from this trigger.
Use a foreground timer while active and unique network-constrained WorkManager work for durable wakeups.
Replace delayed wakeups without cancelling an in-flight exchange.
Read the current deadline when waking so obsolete timers cannot dispatch early.
Reconcile the durable intent on startup and periodic wakeup to cover process death between commit and enqueue.

Open Local from Room before evaluating resume freshness.
Request work on backgrounding with outstanding edits, reconnect with eligible work, and resume with pending work or no complete pass in the last five minutes.
Schedule approximately hourly checks even when idle.
Use backoff for transient connectivity or service failures because a connected network does not guarantee the mini is reachable.
Manual Sync bypasses delay and backoff while preserving identity, permission and editing guards.
Defer the pass during an active draft, gesture or local write recovery and recheck before applying results if editing began during a request.
Resume on save, cancellation or recovery without discarding newer edits.

### Keep status useful after restart

Extend Room additively with scoped scheduling metadata, committed catalogue and activity outcomes, last success times, last observed grants and outstanding reasons keyed to records and logical saves.
Reference existing attempts and snapshots for attempted values.
Reclassify an interrupted run on restart from durable state rather than leaving a permanent busy indicator.
Record partial progress without advancing the complete exchange timestamp.
A verified read-only pass can establish freshness while undelivered edits remain pending.

Use the existing tappable quarter of row two.
Local write errors and recovery take priority, followed by required intervention, progress, ordinary waiting and freshness.
Show an explicit offline state only with evidence of connectivity loss.
Use local save feedback before the first successful exchange.
Expose the logical count, full timestamps, permissions and separate links to outstanding work, correction history and reporting warnings in the dashboard.
Keep manual result details and Retry available.
Background success needs no dialog.

### Recover the smallest affected unit

Persist definitive rejections and their relevant input versions so a timer cannot resubmit unchanged invalid data with a fresh UUID.
Re-evaluate held work when the observed dependency, permission or attempted value changes.
An uncertain response requires exact replay before issuing a replacement.
Keep a shared boundary or transfer together and skip only work that depends on a blocked record.
Route a recoverable booking to its date and editor, checking that the current version still matches before saving.
Preserve the original attempt and link any corrected replacement under current preconditions without counting the displaced work twice.
Changing a booking’s project affects that booking alone.
Leave unmatched catalogue records intact and show their evidence through project details.
Explicitly linking one catalogue identity to another is deferred because it could change the meaning of historical entries.

## Risks / Trade-offs

- Android may delay scheduled work, so give the user an immediate manual route and show actual success times.
- Repeated network failures can drain power, so use constrained work and backoff while keeping structural failures out of the retry loop.
- A background pass can complete while the user is editing, so test the guard again at commit and preserve any frozen request if interrupted.

## Migration Plan

Upgrade Room 18 without resetting existing bookings, attempts, cursors or association evidence.
Start with unknown freshness and register automatic work only for eligible installations.
Verify read-only behaviour before any separately authorised live write rehearsal.
To suspend automation, cancel scheduled work and invalidate active runs while retaining Room state and manual recovery in the compatible build.
Revoking a server write grant stops that delivery channel while preserving reads.
