# Align Android storage and editing with the contract

[Activity 24c.4 on the roadmap](../README.md) · [Mobile sync plan](../synchronise-timesheets/proposal.md) · Outline proposal

## Scope

Use the 24c.2 library to map local records, server identities and revisions.
Preserve unscheduled and off-screen time, allocated ticket amounts, nullable fields and legacy records during Room migration.
Keep pending snapshots and Undo and Redo protections intact.

## Demonstration

Upgrade a populated offline database and preview fixture data without uploading or overwriting pending work.
Verify a notes edit preserves link IDs and amounts.
