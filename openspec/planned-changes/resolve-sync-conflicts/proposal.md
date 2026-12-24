# Run background sync and recover interrupted work

[Roadmap](../README.md#android-and-web-synchronisation) · 24e · [Mobile sync plan](../synchronise-timesheets/proposal.md) · Outline proposal

## Scope

Reuse [manual sync](../sync-android-edits/proposal.md) and its reconciliation rules in background work.
Download the complete authorised catalogue on each background sync and use incremental pages for activities.
Evaluate WorkManager for durable retries, connectivity constraints, backoff and coordination with manual sync.
Pause delivery when authorisation expires while preserving offline editing.
Keep blocked operations and their attempted values available for review when references are stale or ownership is incompatible.
Allow unrelated changes to proceed and submit a corrected operation with a new UUID and current revisions.
Keep reporting warnings separate from delivery failures.

## Demonstration

Interrupt a background upload, restart offline, edit another day and reconnect.
Verify convergence without duplicate writes or loss of a later web correction.
Recover from an expired activity cursor with pending work intact.
Show that a reporting overlap never triggers repeated uploads.
