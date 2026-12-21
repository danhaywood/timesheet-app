## Context

The [timesheet domain](../../specs/timesheet-domain/spec.md) stores activities on an owner's working day, with a project identifying the client.
[Seb's original import](../archive/2026-12-21-import-seb-dsp-timesheets/design.md) now uses a Causeway view model and session-bound review with Replace, Append and Skip decisions.
The [proposal](proposal.md) introduces a client calendar that both the import and later reporting features can use.

## Goals / Non-Goals

- Share the same inclusive dates across all of a client's projects and owners.
- Support whole months and custom ranges without hard-coding a December rule.
- Allow a single spreadsheet to be reused for two periods while isolating their writes.
- Leave issuance dates, invoice locking, persistent import drafts, Andi's parser and report generation to separate changes.

## Decisions

### Store periods and derive membership

Add an `InvoicingPeriod` entity in the timesheet module following the UUID and version conventions of `RecordBase`.
Use a fixed client, a required display name and two inclusive `LocalDate` values.
Provide list and create actions in the authenticated Wicket viewer, a client collection and an action to change the label and dates together.
Default the dates to the first and last days of the current month using the interaction clock.
Display the client, label and range in the title, with an Identity and Metadata layout and an activities collection.

Select work using the activity's project client and working day date.
This includes manual bookings, avoids backfilling foreign keys and prevents a multi-client working day from acquiring one incorrect period.
A boundary change affects the selection immediately and leaves the underlying bookings unchanged.
For reverse navigation, show a single matching period in the working day's Identity fieldset or multiple matching periods beneath Time.
The working day stays with its owner even when a period is amended or work for another client is recorded.
Gaps are allowed because periods need not be prepared for every client before recording time.

### Enforce non-overlap on every write

Reject an inverted range and allow a single day.
For the same client, an existing period overlaps when `existing.start <= proposed.end && proposed.start <= existing.end`.
Exclude the period being amended by stable identity.
Return the conflicting label and dates in the validation message.
A unique key on the endpoints alone would miss partial overlaps and containment.
Serialize mutations on the client row with a pessimistic write lock, then repeat the overlap query in the same transaction using current database state.
This also covers competing first periods when there are no period rows to lock.
Retain optimistic version checks for stale amendments.

### Launch imports from the selected period

Replace the unrestricted Timesheets import entry with an Import Seb action on DSP periods.
Use a Causeway mixin in the webapp so the domain module stays independent of the session-backed view model.
A period for ECP can already show ECP work and will gain Andi's action in Activity 21.
Keep period identity in the server-side import context from the first screen onwards.
Display the client, label and range on the view, and keep the pasted cells and decisions out of URLs.

### Filter by date before validating booking details

Keep the request size, line count and safe row framing checks for the whole paste.
After recognising the optional header and blank lines, parse the first cell of each data row and retain its physical line number.
An invalid or missing date blocks the batch.
For a readable date outside the range, collect a warning with its date and line number and skip business validation.
Read an excluded duration only for an optional ignored subtotal and mark incomplete totals explicitly.
Determine the data width from the header or the first included row.
An ignored row cannot impose a column format on later rows.
Pass only included rows to ticket grouping, conflict detection, planned totals and writes.
Show ignored rows separately from exact matches and explicit Skip choices.
The date inclusion rule can be shared with Andi's later minute-based import.

### Recheck period and decisions together

Capture period UUID, version, client UUID and boundaries in the review.
Retain the existing session checks, expiry and activity comparison.
Changing the period starts a fresh review and clears all decisions.
At confirmation lock and reload the period after the existing owner, day and client locks, respecting the client-before-period order used for amendments.
Check identity and revision before any replay shortcut or mutation.
Recompute the plan against the verified dates and reject any stale or substituted selection without partial writes.

## Risks / Trade-offs

- An incorrect cutoff could silently omit legitimate work.
  Show all ignored lines and dates, and disable Confirm with a reason when no rows qualify.
- Reusing an old preview after an amendment could affect a neighbouring period.
  Invalidate even a label-only revision to keep confirmation consistent with what was reviewed.
- A full December and two DSP parts cannot coexist.
  Shorten the existing December range before creating its second part.

## Migration Plan

Add the period table and client reference without changing existing bookings.
Provide demo fixtures for DSP December 2026 Parts 1 and 2 and ECP December 2026.
Keep ordinary installations unseeded and document how to create the first period.
Rollback can leave the additive table unused while retaining recorded activities.

## Acceptance example

Paste [Seb's workbook](../archive/2026-12-21-import-seb-dsp-timesheets/seb-dec-2026-part-1.xlsx) including its header into each period.

| DSP dates in December 2026 | Included | Ignored |
| --- | --- | --- |
| 1–11 | 31 rows, 64.00 h | Lines 33–35, 4.00 h |
| 12–31 | 3 rows, 4.00 h | Lines 2–32, 64.00 h |

Only Part 2 encounters the seeded 14 December activity.
On a clean destination both imports together yield 34 activities, 10 tickets and 68.00 hours.
