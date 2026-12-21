# Track pending edits and show the count

[Activity 23b on the roadmap](../README.md) · [Mobile sync plan](../synchronise-timesheets/proposal.md) · Outline proposal

## Scope

Persist one logical pending operation in the same Room transaction as each successful local edit, including catalogue and ticket changes.
Cover description and colour edits and standalone ticket creation and deletion from [project details](../../changes/archive/2026-12-21-refine-android-catalogue/proposal.md).
Keep the operation UUID, dependency order and affected records across dates and restarts.
Count a shared boundary once and an activity with its tags once.
Exclude drafts, failed writes and retries.
Coalesce eligible unsent changes and handle Undo and Redo before and after dispatch.
Show an accessible count distinct from save status without implying a server connection.
Keep pre-existing local data separate for first connection in 23c.
Use simulated receipts and conflicts until 23d connects the outbox.

## Demonstration

Adjust a boundary and delete another day’s entry in airplane mode.
Restart with two pending, deliver the first acknowledgement twice and verify one remains.
Resolve and acknowledge the remaining operation and verify zero.
