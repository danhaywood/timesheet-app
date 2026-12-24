## Context

The [proposal](proposal.md) prioritises frequent comparisons on a Pixel 6 Pro.
DailyTimeline currently shares its header between the working editor and a debug sample.
Its status row gives way to edit controls during selections.
WorkingTimeline.select starts a local observation and clears the current day on a date change.
The [connection check](../archive/2026-12-23-connect-android-to-backend/design.md) verifies the owner for the current week and discards the result.

## Goals / Non-Goals

Keep one day and one viewport while changing the source in one tap.
Support a useful server read even when the phone has unrelated pending edits.
Exclude a seven-column calendar, automatic reconciliation, persistent caching, background refresh and uploads.

## Decisions

### Keep the working header to two rows

The first row keeps navigation and the source selector within one tap.
The second gives zoom roughly three quarters of the width and status the remaining quarter.
The sketches show the Pixel layout with words for icons.

```text
Local
 ‹ 14 Dec ›   Today    ↶    ↷        [Phone]     ⋮
 − ─────────────●──────── +   100%   Saved locally
                                     3 pending
──────────────────────────────────────────────────
Server
 ‹ 14 Dec ›   Today       ⟳           [Cloud]    ⋮
 − ─────────────●──────── +   100%   Read-only
                                     17:47
──────────────────────────────────────────────────
```

Keep the date tappable for the picker and use a calendar icon for Today.
Reserve the same width for adjacent Undo and Redo in Local and a centred Refresh in Server.
Anchor source selection and overflow at the trailing edge.
At the Pixel’s 411 dp width show one 48 dp button depicting the current source, phone for Local or cloud for Server.
A tap switches to the other source and the tooltip and accessible action name the destination.
Show both segments when the width accommodates the date and nine distinct controls.
Use a filled selected segment, a non-colour selection cue and accessible selected state.
Give each icon an accessible name and long-press tooltip, including Local and Server for the source buttons.

Use the same two-line status height in both sources to avoid shifting the grid.
Keep minus, the zoom slider, plus and the percentage reset directly accessible.
Show local save state and pending count separately, or Read-only and the last successful fetch time.
Tapping status reveals the full message, including verified owner and full fetch date and time for a downloaded week.
Keep server loading, error, retry and empty-day feedback visible in the preview body when necessary.
Temporarily replace the second row with contextual editing or save recovery actions and guard source changes until the operation is resolved.
Keep 48 dp touch targets and allow wrapping on narrower displays or with enlarged text.

Offer Projects and Totals only in Local overflow.
In Server overflow show Off grid with a count when there is work outside the grid.
Both menus offer Connection and About and the existing About → Connection route remains available.
Leave the isolated debug sample unchanged.

### Keep the viewport independent of the data

Own the selected date and zoom state above both rendering paths.
Keep the same vertical scroll state through loading and failure, preserving the time at the top of the grid when layout changes and clamping only at grid boundaries.
Keep the local day alive across same-date switches so Undo, Redo and palette position survive.
Use the existing date selection path for actual date changes in either source, including the usual expiry of local history.
The preview can render independently of local observations.
Retain source, viewport and in-flight work through activity recreation without serialising remote records.
A fresh process starts on Local today.

### Fetch by verified connection and Monday

Use the verified origin and owner from 24c.7a and repeat its Room owner agreement check.
Without a binding, offer the existing Connection dialog and return to Local until the user chooses Server again.
Extract the validated weekly read from checkWeek and the conversion of decoded values from previewWeek.
Use MyWeekRequest with the selected local Monday and expected owner, validating original bytes once before mapping.
Keep Check connection independent of the preview and leave the existing offline fixture entry point available.

Keep one successful AndroidWeek with its origin, owner ID, Monday and fetch time in the activity ViewModel.
Use the result for repeated switches and navigation within the week, even offline.
The timestamp describes the last successful read and makes no claim about current connectivity.
Only entering Server without a matching week, crossing a week boundary in Server, Refresh or Retry triggers a preview request.
Moving through Local alone never fetches.
Use a request generation and connection identity to reject obsolete callbacks.
Coalesce same-week requests, cancel unfinished loads when leaving Server and clear the previous result before replacement.
Disconnect, access denial or incompatible owner invalidates preview data and open details.
A failed refresh shows recovery actions with no old bookings under the selected date.

### Share rendering without enabling writes

Share time axis, grid, colours, zoom and hit testing.
Pass only inspection and navigation callbacks into the server view.
Resolve codes, ticket numbers and descriptions from the downloaded catalogue.
Keep a separate accessible list for unscheduled work and any scheduled activity outside the visible grid.
Use an activity chooser where compressed entries overlap touch targets.
Keep Room, local history, pending operations and server references outside the preview write path.

## Risks / Trade-offs

- A reused week can become stale after a web edit or a server permission change, so show the fetch time, offer Refresh and clear data on observed denial.
- The server grid has more horizontal space without the palette, so verify vertical alignment using clock labels at both zoom limits.
- A slow or invalid response can mislead users if presented as an empty day, so show explicit loading and failure states with an immediate Local action.
