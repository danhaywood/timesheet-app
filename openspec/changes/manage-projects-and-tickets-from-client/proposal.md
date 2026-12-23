# Manage projects and tickets from the Android client page

[Activity 24c.5b](../../planned-changes/README.md#android-and-web-synchronisation) · Active on `main`

## Why

The immutable project code introduced by [24c.5a](../archive/2026-12-23-simplify-timesheet-identity/proposal.md) identifies a project throughout Android.
The client page can bring together its active projects and shared tickets, including tickets prepared before the first booking.

## What Changes

- Use the code as the sole project label and remove the project name field.
  Keep colour, optional description, status and permanent client ownership.
- Show the saved client’s active projects and an **Add project** button with the client preselected.
- Show the ten most recently used distinct tickets and **View all** for the full searchable catalogue, including unused tickets.
- Move ticket management from project details to client details and keep the activity ticket picker.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `project-management` covers code-only editing and search.
- `client-management` covers active projects and project creation from a saved client.
- `activity-tickets` covers recent tickets and full management from the client page.
- `daily-timeline` uses project codes in the palette, bookings, choosers and accessibility labels.
- `monthly-totals` labels project rows with codes in both views.
- `local-timesheet-storage` preserves existing data and separates code validation from legacy name uniqueness.

## Impact

Android Compose screens, catalogue navigation, Room and Android tests change.
Preserve existing bookings, pending edits and the shared weekly exchange.
Backend and Web naming rules remain unchanged.
This work can proceed offline independently of 24c.6 and the deferred preview.
