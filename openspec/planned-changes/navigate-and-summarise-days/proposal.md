# Review daily and per-project totals

[Roadmap](../README.md) · Outline proposal

## Why

Daily and per-project totals help the user check whether the recorded day matches their recollection.

## Proposed scope

Show totals for the day selected through [offline day navigation](../../changes/archive/2026-12-20-persist-timesheet-locally/proposal.md).
Derive daily and per-project totals from recorded intervals and refresh them after edits, Undo and date changes.
Decide how Domestic contributes to work and overall totals.
Preserve blank time without counting it as work.

## Demonstration

Enter Alpha 09:00–10:00, a blank quarter-hour and Beta 10:15–11:00.
Check 1h45 recorded, with 1h for Alpha and 45 minutes for Beta.
Navigate away and back offline and verify the same totals.
Reassign Beta’s entry to Alpha and verify that Alpha now accounts for all 1h45.
