# Upload edits and synchronise incremental changes

[Activity 24d on the roadmap](../README.md) · [Mobile sync plan](../synchronise-timesheets/proposal.md) · Outline proposal

## Scope

Build manual two-way sync on the 24b queue and confirmed 24c.7 identity mappings.
Use the explicit command, patch and conflict codecs from 24c.3 and retain the original operation UUID on retries.
Agree first-sync treatment of existing work, then exchange clients, projects, tickets, links, activities and deletion markers in dependency order.
Extend backend operations where the weekly API lacks incremental reads or catalogue writes.
Commit pages with their cursors and support snapshot recovery.
Use revision checks and durable operation receipts to retry safely, including atomic boundary changes.
Preserve backend allocations and distinguish omitted links from removing the last ticket.
Show blocked operations and keep incompatible edits pending for explicit resolution in 24e.
Leave background scheduling to 24e.

## Demonstration

Sync an offline activity and retire and restore its project on the web.
Lose an upload reply, make an intervening web edit and replay the upload without overwriting it.
Check that a second pass is a no-op and an overlap remains pending.
