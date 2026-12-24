## Context

The [proposal](proposal.md) applies the 24c.7c intersection rule to Android.
Server already decodes distinct UUIDs and immutable origin.
Local currently reuses a placement check on read, treats early work as a single lower bound and assumes adjacent list items are neighbours.
Those assumptions can reject a valid stored day, hide a second booking or select a false gap.

## Goals / Non-Goals

Keep ordinary days visually unchanged and make each concurrent booking discoverable by touch and TalkBack.
Support incremental local correction without writing Server data into the device.
Keep remote writes, conflict merging, reporting calculations and catalogue bootstrap outside this change.

## Decisions

### Compute lanes before drawing

Project each source into a common immutable list of UUID, creation origin and exact half-open intervals on the recorded day.
Keep source-specific details keyed by UUID.
Sort by start and UUID and sweep with a running maximum end to split groups whenever the next start reaches that end.
Use the whole day before viewport clipping so scrolling and zoom never change placement.
Single bookings occupy full width.

Within each group reserve lane zero by considering ANDROID first, then WEB and IMPORT together, sorting each tier by start and canonical UUID.
Accept each candidate that intersects no reservation in lane zero.
A purely chronological pass could displace a later Android capture.
Place the remainder by start and UUID into the first available secondary lane, reusing a lane at its exclusive end.
Keep each booking in its lane and the group width allocation constant through the whole group.
A long secondary bar can therefore continue alongside an empty main lane.
Use the same assignments in both sources.

### Select by identity

For WEB 09:00–10:30, ANDROID 10:00–11:00 and IMPORT 10:15–10:45 the group looks like this during the three-way clash.

```text
Local    | ANDROID                | W | I |  palette
Server   | ANDROID    | WEB    | IMPORT   |
```

Reserve narrow project-coloured bars within the Local grid and leave the palette untouched.
In Server divide the group width equally and elide labels before reducing time accuracy.
Use an overlap glyph with spoken text and an accessible list of affected activities, separate from the pending indicator.
Keep actual geometry for drawing and expand hit areas to at least 48 dp for selection.
Combine candidates from all matching lanes in the existing compressed-time chooser, ordered by time then UUID.
Include full times, code, origin and a distinguishing detail or stable ordinal for otherwise identical rows.
A dense group can use the list even if individual labels cannot fit.
Resolve ambiguous targets before starting any edit and retain scrolling and pinch handling.
Use the existing editor in Local and inspection sheet in Server.
Preserve the shared viewport and the Server Off grid list.

### Compare complete days

Separate structural checks on stored days from transition checks on manual edits.
Preserve identity, policy, precision, links and exact off-grid data, including the protected portion crossing 05:00.
Handle the existing early-work protection independently of which lane is drawn.
Use the union of occupied intervals for gap filling and free slots.
Find touching endpoints explicitly by UUID and disambiguate multiple neighbours.

For each changed UUID compare its intersection with every other UUID before and after the proposed transaction.
Compute seconds as max(0, min(endA, endB) − max(startA, startB)) and use zero for absent pairs.
Checking only total excess could transfer a clash to someone else's booking.
Validate both sides of a shared boundary together.
Use the same predicate in previews, editor save and the Room transaction after checking the stored snapshot.
For editor bounds use the greatest end at or before the original start and the least start at or after its end.
Existing intersections must leave the original endpoints selectable.
Retain the two-hour fallbacks and reject illegal candidates with a reason.

Only exact retained Undo and Redo snapshots may restore an earlier clash after a correction.
Keep stale-write and history invalidation checks and normal pending-operation reversal.
Recompute warnings from the resulting day, independently of delivery state.

## Risks / Trade-offs

- A priority lane can leave some horizontal space unused, but keeps cards stable while reading a long interval.
- Dense groups can exhaust label space, so the chooser and overlap list must expose every UUID without relying on colour.
- Day sizes are small enough for pair comparisons on changed records, and layout can be cached by day content across gesture frames.
- Earlier Android versions may reject a replicated overlapping day, so exercise persisted overlaps on disposable stores until 24d introduces live sync.
