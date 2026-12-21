# Resolve conflicts and synchronise in the background

[Activity 24e on the roadmap](../README.md) · [Mobile sync plan](../synchronise-timesheets/proposal.md) · Outline proposal

## Scope

Offer explicit resolution for overlaps, delete-versus-edit conflicts, stale references, ambiguous identities and changed allocations.
Show the attempted and current values and retain the local version until the user chooses a resolution.
Accept the server state or submit a corrected edit with a new operation UUID and current revisions.
Keep unresolved work visible in the count while unrelated edits continue.
Evaluate WorkManager for durable background retries with connectivity constraints, backoff and coordination with manual sync.
Pause on expired credentials or unresolved conflicts without blocking offline entry.

## Demonstration

Create overlapping bookings independently, reconnect and resolve the conflict without losing unrelated entries.
Interrupt background sync, restart, reconnect and verify convergence and a zero pending count with no duplicate writes.
