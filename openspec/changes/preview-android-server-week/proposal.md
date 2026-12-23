## Why

Dan can [verify his private connection](../archive/2026-12-23-connect-android-to-backend/proposal.md) on the Pixel and wants to check server bookings against phone edits repeatedly before two-way sync arrives.
Keeping the same day and visible time while switching makes differences easy to spot.

## What Changes

- Give the timeline more room with a two-row header and a one-tap phone / cloud selector for Local and Server, using one current-source button on the Pixel and two segments on wider screens.
- Group date navigation, calendar Today, history or Refresh, source selection and overflow on the first row.
- Share the second row between zoom and compact status, replacing it with contextual controls during edits.
- Move Projects and Totals into Local overflow and offer Connection and About in both sources, retaining About → Connection.
- Share the selected calendar date, zoom and vertical scroll position in both directions.
- Download the selected week on demand, reuse it in memory across repeated switches and offer explicit Refresh.
- Show one read-only server day with activity details and unscheduled work, plus the verified owner and time of the last successful download.
- Make Local immediately available during loading, failures and loss of connectivity.
- Keep comparison and matching in 24c.7c and all data exchange that changes stored work in 24d.

## Capabilities

### New Capabilities

- `android-week-preview` covers switching, week retrieval, read-only inspection, recovery and isolation of local work.

### Modified Capabilities

- `daily-timeline` separates date navigation from zoom while retaining accessible controls, offline editing and the existing debug sample.

The connection settings remain available from About.
The connection check still discards its payload, and a separate preview request uses the verified binding.

## Impact

Activity 24c.7b affects Android Compose, timeline navigation, weekly mapping, mobile reads and Android tests.
It reuses the existing MyWeek contract and requires no backend changes, Room migration or new credentials.
