# Align Android storage and editing with the contract

[Activity 24c.5 on the roadmap](../../../planned-changes/README.md) · [Mobile sync plan](../../../planned-changes/synchronise-timesheets/proposal.md) · Completed on `main`

## Why

[24c.3](../2026-12-22-introduce-shared-kotlin-dtos/proposal.md) supplies validated weekly reads to both clients.
Android currently represents work as visible timeline intervals and ticket tags.
A day replacement can lose unscheduled time, hidden intervals and allocated seconds even when the only intended change is a note.

## What Changes

- Map validated fixture responses to an isolated Android week using the shared JVM library.
- Upgrade existing Room databases offline and preserve local identities, server metadata, exact times and nullable catalogue values.
- Preserve ticket link identities and amounts across edits, history and pending snapshots.
- Demonstrate a populated upgrade, a fixture preview with pending work and a notes-only edit.

## Capabilities

### New Capabilities

- `android-week-mapping` covers validated, owner-scoped fixture mapping without changes to local work.

### Modified Capabilities

- `local-timesheet-storage` preserves legacy data and time outside the editable grid.
- `activity-tickets` retains allocated seconds and link identities during edits.
- `pending-edits` protects existing operations and carries the richer day through Undo and Redo.

## Impact

Changes are confined to the Android app, its Room schema and tests.
Room records, identity mappings, retry state, pending commands and history remain private to Android.
Compose Web adoption proceeds independently in 24c.4.
Authentication, live downloads, reconciliation and uploads remain in later [sync stages](../../../planned-changes/synchronise-timesheets/proposal.md).
