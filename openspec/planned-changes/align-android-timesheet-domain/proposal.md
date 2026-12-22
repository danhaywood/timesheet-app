# Align Android storage and editing with the contract

[Activity 24c.5 on the roadmap](../README.md) · [Mobile sync plan](../synchronise-timesheets/proposal.md) · Outline proposal

## Scope

Map the validated Apollo read models from 24c.3 to Android records, server identities and revisions.
Keep Room rows, identity mappings, pending commands, retry state and edit history internal to Android.
Preserve unscheduled and off-screen time, allocated ticket amounts, nullable fields and legacy records during Room migration.
Keep pending snapshots and Undo and Redo protections intact.

## Demonstration

Upgrade a populated offline database and preview fixture data without uploading or overwriting pending work.
Verify a notes edit preserves link IDs and amounts.
