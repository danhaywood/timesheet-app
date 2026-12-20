# Manage the project palette

## Why

[Offline days](../archive/2026-12-20-persist-timesheet-locally/proposal.md) now survive a restart, but the user still has to record real work under six fixed project names.
The palette should reflect current work while keeping earlier timesheets readable when projects change.

## What Changes

- Open Projects from the working timeline to create, rename, recolour, deactivate or reactivate projects offline.
- Keep a flat list with unique display names and optional aliases.
  Search by name or alias and show every match when projects share a nickname.
- Show active projects in both palette positions and for new assignments in the allocation editor.
  Keep the existing order and append new projects.
- Show the latest name and colour on earlier entries while preserving their project identity, times and notes.
  Allow corrections to entries on inactive projects and keep allocation Undo available.
- Retain the six initial projects, including Domestic for longer chores, and keep breaks optional.
  Leave the debug sample fixed and separate.

## Capabilities

### New Capabilities

- `project-management` covers project editing, validation, alias lookup and the active project list.

### Modified Capabilities

- `daily-timeline` uses the active palette and keeps earlier allocations editable when a project leaves it.
- `local-timesheet-storage` upgrades existing installations and persists project changes without losing saved days.

## Impact

The Android `:app` module needs a Compose project manager, a Room migration from schema 1, updated repository queries and tests for both palette layouts and previously recorded work.
No network, account or new runtime service is required.
Project hierarchies, manual reordering, permanent deletion, [totals](../../planned-changes/navigate-and-summarise-days/proposal.md), voice and sync remain outside this change.

## Demonstration

In airplane mode, record an Alpha entry yesterday and rename Alpha to Atlas with the alias North.
Create Borealis with the same alias and search for North to see both projects.
Deactivate Atlas and verify yesterday’s entry still shows Atlas while the palette offers Borealis and omits Atlas.
Record a Domestic chore today, leave a coffee break blank and restart.
Check both days and reactivate Atlas to return it to its original palette position.
