# Tag activities with ticket numbers

[Roadmap](../README.md) · Outline proposal

## Why

A single recorded activity can cover several tickets, and the same ticket can span several activities or projects.
Unrelated projects can also use identical ticket numbers for different work.

## Proposed scope

### Ticket identity and sharing

Every activity (an allocation on the timeline) can have zero, one or several distinct ticket tags.
An untagged activity is complete and valid for every project, including during export and sync.
Store ticket numbers as text so values such as `PF-123`, `PROPER-786` and `WI#1234567` keep their punctuation and any leading zeros.
Keep ticket links separate from free-text notes and project aliases.
An allocation still belongs to one project and contributes its duration to monthly project and applicable client totals exactly once.

Add a boolean `allowSharedTickets` to Project, exposed as **Allow shared tickets** in the project editor.
Default it to off for existing and new projects.

- With sharing off, look up and create tickets within that project only.
  The same number in another project identifies a different ticket.
- With sharing on, allow the user to select or create a shared ticket across participating projects or keep a ticket local.
  Label the scope when a local and a shared ticket have the same number.
  A project’s local tickets stay private to that project.

Identify a ticket by its scope and number, with a stable ID for links from multiple allocations.
Changing the flag governs future choices and preserves historical links.
Enabling sharing never publishes or merges existing local tickets automatically.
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
Keep details separate for identically numbered tickets in different scopes.
Use the stable ticket ID for sync and allow exports to include the number and available details without duplicating activity duration.

### Questions before implementation

- Which ticket fields would make exported timesheets more useful?
- Should ticket matching ignore letter case, and should a project be able to promote a local ticket to shared explicitly?

## Demonstration

Enable sharing for Alpha and Beta and leave it off for Gamma.
Record 09:00–10:00 on Alpha without a ticket and verify that the hour saves immediately.
Reopen the activity and add shared `PF-123` and local `PROPER-786`.
Verify the hour counts once.
On Beta, tap the recent `PF-123` suggestion and add `WI#1234567`.
On Gamma, confirm that the shared ticket is absent from suggestions and that typing `PF-123` creates a separate local ticket.
If ticket details are enabled, add a title to the shared ticket and verify that Alpha and Beta see it while Gamma’s local ticket stays unchanged.
Remove both tags from Alpha in one edit and verify it saves without tags while Beta still has both of its tickets.
Undo, restart offline and verify all three activities retain the correct tags and scopes.
