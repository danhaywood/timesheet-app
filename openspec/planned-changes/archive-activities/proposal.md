# Archive and restore individual activities

[Roadmap](../README.md) · Activity 13 · Outline proposal

## Why

An activity can be complete even while its project remains available for new work.
A project can also be retired while its individual activities remain unarchived.

## Proposed scope

- Give each recorded activity (allocation) an `archived` boolean, defaulting to false.
- Start **all existing activities unarchived**, including entries on retired projects and all sample activities.
  New activities also start unarchived.
- Allow the user to archive and restore an individual activity offline.
  Make the status visible and accessible and keep archived entries available for review.
- Preserve the activity ID, date, times, project, notes and ticket links.
  Retiring or reactivating a project must never change any activity’s archive status.
- Carry the flag through storage, Undo and future synchronisation independently of deletion.

## Questions for the full proposal

Should archived activities remain editable or require restoration first?
Should reports or exports offer a filter for archived activities?

## Demonstration

Start with two unarchived TDA1 activities and an unarchived activity on retired Beta.
Archive one TDA1 activity and restart offline.
Check that only that activity is archived, then restore it and verify all three retain their original details.
