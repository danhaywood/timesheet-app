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

### Put Option D in the existing status area

Keep Today, date navigation, zoom and About in place.
Use Material 3 single-choice segmented buttons with labelled, accessible selected state.
Reserve equal header height across modes where possible so the grid stays aligned.

```text
Local                                  Server
Today     150%      Undo Redo About    Today     150%       Refresh About
 ‹ 14 Dec ›      − ━━━━━●━ +            ‹ 14 Dec ›      − ━━━━━●━ +
[✓ Local | Server ] Totals Projects    [ Local |✓ Server ] Read-only
Device only · 3 edits pending sync     Dan · Fetched 14 Dec 12:47
───────────────────────────────────    ───────────────────────────────────
14:00    TDA1              │ TDA1      14:00    TDA1
```

Keep the existing local save messages, pending count and recovery actions distinct.
Wrap controls on narrower screens or at large font sizes while preserving 48 dp touch targets.
Give active edits, pending selections and save recovery priority over switching.
A separate preview screen would require coordinating two navigation histories and a menu would add a tap to every comparison.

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
