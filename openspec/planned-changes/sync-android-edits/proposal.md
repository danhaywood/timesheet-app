# Synchronise the catalogue and activities manually

[Roadmap](../README.md#android-and-web-synchronisation) · 24d · [Mobile sync plan](../synchronise-timesheets/proposal.md) · Outline proposal

## 24d.1 Baseline and catalogue

Coordinate a fresh Android and backend baseline with the [PostgreSQL cutover](../../changes/archive/2026-12-24-migrate-backend-to-postgresql/proposal.md).
The current test stores may be reset for this initialisation.
Seed one agreed catalogue on the backend and download it on first connection.
Preserve ordinary offline work and pending operations on subsequent reconnects and recovery.

Replicate the entire authorised catalogue bidirectionally, including unused starter records, inactive projects and clients excluded from totals.
No catalogue record is intended to remain local only.
Use immutable client and project codes and normalised ticket numbers, preserving permanent client ownership.
Respect access restrictions and distinguish missing permissions from deletion.
Extend the backend with catalogue writes and incremental reads where needed.
Publish dependencies before activities even when starter records have no pending creation operation.
Persist the common baseline, server revisions and cursors.

Demonstrate that an unused project created on either side reaches the other.
Retire and restore a project without losing historical bookings or duplicating the project.

## 24d.2 Activities and concurrent edits

Synchronise Dan's activities, ticket membership and deletion markers using the 24b queue and 24c.3 command codecs.
Preserve owner scope, activity UUID and immutable origin.
Distinguish omitted ticket membership from explicitly clearing the final ticket.
Apply incremental pages atomically with their cursors and support snapshot recovery.
Retain the same operation UUID on retries and require durable receipts.

Compare both versions with their last common state.
Keep one-sided changes and merge independent changes to the same activity.
Treat an interval as a unit and preserve both sides of an atomic boundary adjustment.
When changes to the same unit are incompatible, the web correction wins, including concurrent delete versus edit in either direction.
Retain an inspectable history of overridden Android edits.
An unchanged server value has no priority over an offline edit.
Determine whether modification provenance beyond revisions and the baseline is needed when designing the protocol.
Keep structural errors such as incompatible permanent ownership visible without blocking unrelated edits.

Preserve distinct activities even if they overlap.
Acknowledge successful replication and flag the overlap for reporting under [24c.7c](../define-activity-recording-rules/proposal.md).
Never infer that two activities are the same from matching times or descriptions.

Demonstrate a lost upload reply followed by a web correction and a safe retry.
Merge an Android duration change with a web notes correction and verify competing notes favour the web.
Check both directions of delete versus edit.
Verify that an overlap can coexist with zero pending operations and that another sync changes nothing.
