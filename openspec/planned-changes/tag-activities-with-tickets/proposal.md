# Tag activities with ticket numbers

[Roadmap](../README.md) · Outline proposal

## Why

A single recorded activity can cover several tickets, and the same ticket can span several activities or projects.
Different clients can use identical ticket numbers for different work.

## Proposed scope

### Ticket identity within a client

Every activity (an allocation on the timeline) can have zero, one or several distinct ticket tags.
Save and sync an untagged activity for any project.
Defer DSP work item checks to [backend reconciliation](../reconcile-activity-tickets/proposal.md).
Store ticket numbers as text so values such as `PF-123`, `PROPER-786` and `WI#1234567` keep their punctuation and any leading zeros.
Keep ticket links separate from free-text notes and project aliases.
An allocation still belongs to one project and contributes its duration to monthly project and applicable client totals exactly once.

Identify each ticket by client and number and retain a stable ID for links.
Offer the same ticket across all projects of that client.
When reassigning an activity, retain eligible tags and let the user remove incompatible ones without selecting replacements.

### Timeline and editor

Keep quick entry unchanged so a tap or drag can save an activity immediately without opening a ticket picker.
Place an optional Tickets field below the [project drop-down](../../changes/archive/2026-12-20-refine-android-editor/proposal.md) in the activity editor.
Show selected tickets as removable, accessible chips.
Show recently used eligible tickets as suggestions that the user can add with one tap without opening the keyboard.
Filter suggestions as the user types part of a number or title.
Allow creating a ticket from its number alone and selecting several tickets without leaving the editor.
Offer only tickets eligible for the selected project and prevent duplicate links.
Removing a chip detaches it from this activity alone, even when it is the last chip.
Show tags on the timeline where space permits and expose the full list in the editor.

Save the activity and its ticket links together offline and restore them together on Undo and Redo.
Keep existing untagged entries readable without inventing ticket numbers during migration.

### Optional ticket details for export and sync

Consider letting the user open a ticket from its chip to add a short title and a longer description later.
Store those details once on the ticket so linked activities can reuse them while keeping their own notes.
Keep details separate for identically numbered tickets for different clients.
Use the stable ticket ID for sync and allow exports to include the number and available details without duplicating activity duration.

### Questions before implementation

- Which ticket fields would make exported timesheets more useful?
- Should ticket matching ignore letter case?

## Demonstration

Record 09:00–10:00 on TDA1 without a ticket and verify that the hour saves immediately.
Reopen it and add WI#123456 and WI#123457.
On TDA2, select the recent WI#123456 suggestion.
On an ECP project, verify that the DSP ticket is absent and that entering the same number creates a separate ECP ticket.
Remove both TDA1 tags and save without affecting TDA2 or duplicating any project time.
Undo, restart offline and verify the original links.
