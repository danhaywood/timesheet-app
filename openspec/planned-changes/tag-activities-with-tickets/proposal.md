# Tag activities with ticket numbers

[Roadmap](../README.md) · Outline proposal

## Why

A single recorded activity can cover several tickets, and the same ticket can span several activities or projects.
Unrelated projects can also use identical ticket numbers for different work.

## Proposed scope

### Ticket identity and sharing

Give each new activity (an allocation on the timeline) one or more distinct ticket tags.
Store ticket numbers as text so values such as `PF-123`, `PROPER-786` and `WI#1234567` keep their punctuation and any leading zeros.
Keep ticket links separate from free-text notes and project aliases.
An allocation still belongs to one project and contributes its duration to daily and project totals exactly once.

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
When reassigning an activity, retain eligible tags and ask the user to resolve incompatible ones before saving.

### Timeline and editor

Show ticket numbers as removable, accessible chips in the activity editor.
Let the user type a number, pick a matching ticket or create one, then add more without leaving the editor.
Offer only tickets eligible for the selected project and prevent duplicate links.
Removing a chip detaches it from this activity alone.
Show tags on the timeline where space permits and expose the full list in the editor.

For a new allocation, keep the chosen time and project as a draft until the user supplies at least one ticket.
Explain why the last tag is required and let the user cancel without creating an entry.
Save the activity and its ticket links together offline and restore them together on Undo.
Keep existing untagged entries readable without inventing ticket numbers during migration.

### Questions before implementation

- Should quick entry allow an explicitly incomplete activity that can be tagged later, especially for Domestic or Admin?
- Should ticket matching ignore letter case, and should a project be able to promote a local ticket to shared explicitly?

## Demonstration

Enable sharing for Alpha and Beta and leave it off for Gamma.
Record 09:00–10:00 on Alpha with shared `PF-123` and local `PROPER-786`.
Verify the hour counts once.
On Beta, reuse the same shared `PF-123` and add `WI#1234567`.
On Gamma, confirm that the shared ticket is absent from suggestions and that typing `PF-123` creates a separate local ticket.
Remove `PF-123` from Alpha and verify Beta still has it.
Undo, restart offline and verify all three activities retain the correct tags and scopes.
