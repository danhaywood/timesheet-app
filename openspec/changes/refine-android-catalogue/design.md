## Context

The [project editor](../archive/2026-12-20-manage-projects/design.md) edits aliases and six fixed colours.
[Ticket identity](../archive/2026-12-20-tag-activities-with-tickets/design.md) belongs to a client, while activities own links.
[22a](../archive/2026-12-21-align-android-catalogue/design.md) fixed the project client and upgraded Room to version 7.

## Goals / Non-Goals

Make project details useful for recognising work and maintaining a client's tickets offline.
Preserve activity editing, chronology, totals and history.
Leave editing existing ticket details through activity chips intact.
Exclude bulk deletion, automatic removal of unlinked tickets, project reassignment and synchronisation.

## Decisions

### Identify trial builds

Expose About via an information button next to Undo and Redo.
Read version and variant from BuildConfig and format the package update time in the device timezone.
Show the first 12 hexadecimal digits of the installed base APK’s SHA-256 so successive debug builds with identical version numbers can be compared with a local APK.
Read the file off the main thread only on demand and keep the version visible even if the file is unavailable.

### Open the editor directly from the palette

Let the existing timeline gesture handler distinguish a stationary hold from a tap, scroll or drag using Android’s long-press timeout and movement threshold.
Provide the same shortcut as an accessibility action.
Reuse the current project form and save path and return directly to the timeline on Save or Cancel.
Opening project management dismisses pending range selection without creating an allocation.

### Replace visible aliases with one description

Add a nullable description to the project model, Room row and draft.
Treat blank input as absent and preserve meaningful text, including case, punctuation and line breaks.
Search descriptions by case-insensitive substring alongside canonical code matching.
Allow shared descriptions and list each result once.
Keep the alias table and its existing values without displaying, searching or rewriting them.
Concatenating aliases would invent descriptions and could lose their original structure.
Remove alias-driven validation from ordinary project edits so hidden data cannot block a rename.

### Preview the actual palette colour

Use a hue and saturation wheel with a brightness slider and an editable `#RRGGBB` value as equivalent controls.
Keep one opaque RGB selection, retain hue at zero saturation and preserve the original integer until the user changes it.
Use the palette's contrast logic and display the code and selection indicator alongside the preview.
Keep incomplete hex input local with inline guidance.
Apply the selection to the project draft only when accepted and publish only after project Save.

### Make ticket actions explicit and independent

Offer Tickets for projects with a committed client UUID.
For new or unresolved projects, explain that the project must be saved with a client first.
Show “DSP tickets · shared across DSP projects” when entering from TDA1 or TDA2.
List all tickets for that client including unused ones, with number, title and a way to inspect details.
Reuse the ticket editor's number validation and title matching.
Keep the project draft while navigating into the list and back.
Give ticket creation its own Save and make deletion an explicit action on a selected ticket.
Cancelling project edits leaves completed ticket operations intact, just as inline client creation survives project cancellation.

### Check references before deleting

Query activity links by ticket UUID across every date and project, including inactive projects.
Check draft links and pending ticket edits plus every allocation snapshot in both TimelineDay history stacks.
Serialize a ticket mutation with activity writes and history transitions in WorkingTimeline.
Recheck the client, current ticket and protected IDs when committing and use a conditional Room delete guarded by the absence of links.
Keep foreign keys as a final safeguard.
Refresh the catalogue on conflict and preserve all history instead of dropping snapshots to make a delete possible.
Removing a chip continues to remove only the link.

## Risks / Trade-offs

- A ticket may look unused on the displayed day while earlier work still depends on it.
  Show the relevant reason beside Delete without requiring the user to search other dates.
- A project cancellation could surprise users after a ticket save.
  Label the client scope and separate Save ticket from Save project.
- Arbitrary colours can obscure text.
  Check dark and light colours, both themes, large fonts and non-drag operation on the Pixel.

## Migration Plan

Upgrade Room 7 to 8 transactionally with an initially null description.
Retain the existing project UUIDs, assignments, colours, palette order, aliases, tickets, activity links and totals.
Verify fresh install, populated upgrade, retry and reopen.
A failed upgrade must leave the previous data available for retry.
Do not downgrade destructively.
Before first sync, define how the backend represents descriptions and checks remote references before accepting ticket deletions.
Keep starter identity mappings separate from historical display aliases.
