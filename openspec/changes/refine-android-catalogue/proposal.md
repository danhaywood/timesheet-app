# Refine Android project and ticket editing

[Roadmap before 22b](../../planned-changes/README.md) · [Activity 22a](../archive/2026-12-21-align-android-catalogue/proposal.md)

## Why

On the Pixel, a short explanation of a project is more useful than a list of aliases.
The six swatches also make it hard to distinguish the eight ECP projects.
Preparing or cleaning up a client's tickets currently requires opening a booking.

## What Changes

- Open About from the timeline to identify the installed Android build offline.
- Long-press an active project in the working palette to edit it directly and return to the timeline.
- Replace alias entry with an optional project description and search by code or description.
  Retain existing aliases privately during the upgrade.
- Pick a colour on a wheel, adjust brightness and preview the actual palette label before saving.
  Provide an accessible alternative using a six-digit RGB value.
- Open a named client's ticket list from a saved project's details, including inactive projects.
  View details, search, create tickets with optional details and delete unused tickets without creating a time entry.
- Block deletion if any activity across that client, an open draft, Undo or Redo still references the ticket.
  Show the reason beside Delete and check again at commit.
- Reuse 22a's uppercase input, inline warnings and permanent client selection.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `daily-timeline` — show the installed app version and build details.
- `project-management` — edit and find descriptions, choose accessible colours and open client tickets.
- `activity-tickets` — manage shared tickets independently of activity tags and protect history.
- `local-timesheet-storage` — migrate descriptions and save catalogue edits atomically offline.

## Impact

Android only, including Compose, Room, upgrade tests and a Pixel trial.
[22b](../../planned-changes/track-pending-edits/proposal.md) will track these committed edits.
Before 22c, align Causeway and the shared contract on descriptions and safe ticket deletion.
This change leaves the backend, network transport and pending edit count untouched.
