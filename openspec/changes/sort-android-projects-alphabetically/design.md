## Context

Room reads projects in stored position order and catalogue sync exchanges that position with the web.
TimelineDay.activeProjects supplies the palette, activity editor and client details.
ProjectsDialog filters all projects separately.
The current palette already uses tap, double tap, drag and vertical scroll.

## Goals / Non-Goals

Make active projects easy to find by code while keeping frequent choices near the top on one phone.
Keep project identity, catalogue ordering data, sync and existing timeline gestures intact.
Exclude manual ordering, sort settings, shared favourites and changes to the debug sample.

## Decisions

### Derive one working display order

Keep the original project sequence for snapshots, storage, new project position assignment and sync.
Expose a derived active list for the working UI and reuse the comparator in Projects after filtering.
Compare favourite membership first, then the full code uppercased with Locale.ROOT in ordinal string order, then the original code and stable ID for ties.
Keep punctuation and spaces significant and compare digit sequences as text.
Filter this order by client for client details.
Keep inactive projects alphabetical in their own management section and retain the original inactive option in the activity editor.
Sorting the DAO results would risk writing the displayed order back to the shared catalogue.

### Star a project in Projects

Place a separate 48 dp toggle in the existing project row and keep the rest of the row available for editing.
Use filled and outlined stars with an accessible state and action identifying the code.
Allow removal of a remembered favourite while inactive.
A tap commits immediately and closing the list keeps the change.
A small non-interactive star marks favourites on palette tiles while preserving full accessible codes.
A second tap target on the narrow palette would compete with assignment and drag gestures.

```text
Projects · Active           Working palette
★  TDA1          Edit       ★  TDA1
☆  BA_CM (ADM)   Edit          BA_CM (ADM)
☆  BA_CM (MNT)   Edit          BA_CM (MNT)
☆  TDA2          Edit          TDA2
```

### Store a private set of local project IDs

Use an installation-scoped store in noBackupFilesDir with serialised, atomic writes off the UI thread.
Keep preferences outside Project and Room snapshots so a star cannot trigger a pending edit or change a booking's equality.
Use local project UUIDs, which survive updates and retirement.
Ignore absent IDs and prune only after confirmed deletion or an authoritative complete local read.
A replacement identity starts unstarred even when a label matches.
App data reset clears preferences.
A synced field would change other users’ palettes and require shared conflict rules.

### Preserve the working session

Observe changes in the working screen independently of day reloads and use stable row keys.
After starring or unstarring, show the top of the reordered palette when the manager closes.
Keep the grid viewport, drafts, selection, Undo and Redo intact.
Ordinary navigation and sync retain the existing palette scroll behaviour.

## Risks / Trade-offs

- A failed write could leave misleading stars.
  Publish the new set after successful persistence, retain the previous state on failure and offer retry.
- A filtered or inactive list could hide a saved favourite.
  Resolve favourite membership against project identity independently of list visibility.
- A moved row could redirect an action to a neighbour.
  Bind both actions by project ID and verify scrolling and accessibility on a narrow phone.

## Migration Plan

Existing and fresh installations default to an empty favourite set.
No Room migration or network change is needed.
An older build can ignore the private preference file and use the original stored positions.
