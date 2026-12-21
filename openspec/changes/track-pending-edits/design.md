## Context

RoomDayStore already serialises Android saves and rejects stale writes.
Day history restores entries and links while keeping ticket details.

## Goals / Non-Goals

Track saved local intent across restarts, leaving mobile authentication, server commands and first connection reconciliation for later stages.

## Decisions

- Store changed records as keyed before and after JSON in the existing Room transaction.
  A dirty flag would lose deletions and frozen values.
  Keep ordered links with their entry and include changed ticket details in the same operation.
- Use a persistent FIFO sequence for dependencies and a UUID for simulated delivery.
  Merge only a continuous unsent tail with matching targets, preserving retained ticket details on entry reversal.
  Dispatch freezes the head and a conflict blocks delivery until explicit replacement with a fresh ID.
- Observe a separate count so receipts cannot interrupt editing.

## Risks / Trade-offs

FIFO blocks unrelated work during conflicts but avoids unsafe reordering.
Local payloads require translation and revision mapping before any upload.

## Migration Plan

Add an empty queue in version 9 without backfilling existing records.
Preserve the database on failed migration and use a forward fix for rollback.

## Open Questions

First connection policy remains part of 24c.
