## Why

Catalogue insertion order makes project codes hard to find on the Pixel, especially after replacing projects on the web.
Alphabetical order makes the list predictable, and local favourites keep frequently used projects such as TDA1 within easy reach.

## What Changes

- Show each active project once, with favourites first and each group sorted alphabetically by the displayed project code.
- Use the same order for the working palette, activity project choices, active Projects list and saved client’s active projects.
- Let users toggle a star directly in Projects while offline and see which projects are favourites in the palette.
- Remember favourites on this Android installation across restarts, edits, sync and temporary deactivation.
- Preserve the stored catalogue positions, the original debug sample and existing palette gestures.

## Capabilities

### New Capabilities

### Modified Capabilities

- `daily-timeline` — Display an alphabetical working palette with favourites first and matching activity choices.
- `project-management` — Manage local favourites and distinguish displayed order from saved catalogue positions during creation and reactivation.
- `client-management` — Follow the same ordering within the selected client.
- `android-catalogue-refresh` — Preserve server positions during refresh while maintaining local favourites by project identity.

## Impact

Android project selection, project management, local preferences and associated tests change.
The shared contract, backend, web UI, scheduled delivery and Room schema stay unchanged.
Manual drag ordering and cross-device favourite replication are outside this change.
