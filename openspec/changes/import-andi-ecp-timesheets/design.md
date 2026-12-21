## Context

The [proposal](proposal.md) extends the [period workflow](../archive/2026-12-21-introduce-invoicing-periods/design.md) to Andi.
The first four columns describe the interval and column P describes the work.
The spreadsheet provides no stable activity identifier.
The [booking rules](../archive/2026-12-21-refine-owner-booking-rules/design.md) already preserve whole minutes, and a working day can contain work for multiple clients.

## Goals / Non-Goals

**Goals**

- Reconcile a pasted period against the original times, including gaps and multiple intervals on one date.
- Make additions, removals and excluded dates explicit before the operator saves.
- Support safe retries and preserve work outside the reviewed scope.

**Non-Goals**

- Uploading workbooks, persisting a staging table, exporting charts or changing the weekly editor.
- Requiring tickets for other ECP bookings or changing Seb's import rules.

## Decisions

### Launch from the ECP period

Follow the Causeway webapp mixin and session-backed view model used by [Seb's import](../archive/2026-12-21-import-seb-dsp-timesheets/design.md).
Resolve the active project `BA-CM (MAINT)` within ECP without asking the operator to choose a destination.
ECP allows untagged work, so the importer neither requests nor creates a ticket.
Leave the existing ticketed demo activity on DEMO-103 intact.
Resolve the active minute-based Andi independently of the operator's login.
Show the linked period, Andi and BA-CM (MAINT) throughout review.

Use the current inline Spreadsheet cells editor with OK to preview and Cancel to abandon edits.
Keep Confirm and conflict actions unavailable during an inline edit so old rows cannot be committed accidentally.
Bind the review to the user, session, period snapshot and destination revisions for 15 minutes.
Use an opaque bookmark and invalidate prior decisions on new input or selection.

### Classify dates before interpreting the time columns

Accept tab-separated A–P or A–D ranges, optionally headed Date, From, To, Duration in A–D and Activity in P for the wider range.
Preserve empty tab-separated cells so the Activity value stays at index 15 even when intermediate cells are blank.
Ignore E–O, including the source project in O.
Use the trimmed text from P as notes on each new activity, preserving internal spacing and treating identifiers as plain text.
A blank or omitted P leaves new notes empty.
Show notes beside the proposed interval, including after sorting and trimming.
Validate the existing 2,000-character notes limit on included rows.
Keep Seb's safe framing, 100,000-character limit, 500 data rows and physical line numbering.
After framing, parse the ISO working date and apply the inclusive period bounds.
List readable excluded dates separately without validating their times or using them in comparisons.
Reject missing or unreadable dates because the correct period cannot be determined.

For included rows, parse clock times and elapsed durations separately.
Use the domain's end-of-day convention for a To value of 00:00 and reject intervals spanning two dates.
Compare elapsed minutes against the supplied hours and minutes before planning a write.
For a readable mismatch, show the line, supplied Duration and computed elapsed time as a non-blocking warning.
Use elapsed time as the starting value for every booking and total.
Keep malformed times and unreadable durations as blocking input errors.
Sort by date and start time for validation while retaining the original line numbers.
Treat intervals as half-open so adjacent intervals need no adjustment.
After validating the original durations, compare consecutive included intervals on the same date in chronological order.
If the earlier interval ends exactly one minute after the later start and both start and end times increase strictly, shorten the earlier interval to the later start.
Reject duplicates, containment, equal starts, nonpositive results and overlaps longer than one minute.
Never adjust existing bookings to make room for a paste.
Keep the original cells and physical line numbers for editing and show each changed endpoint in the review.
Use the adjusted intervals for comparison, availability checks and persistence.
Distinguish the sum of supplied Duration values, elapsed time before trimming and final adjusted time so the operator can reconcile both kinds of difference.
Recompute from the original paste at confirmation so retries and reordered pastes yield the same intervals.
Sum exact durations before using the existing decimal reporting conversion.

### Check the original April export

Use the displayed cells in Sheet1 A1:P58 of [the committed workbook](ahuber-apr2026.xlsx).
Column A contains a hidden time component in Excel and column D is formatted as elapsed hours and minutes.
The clipboard supplies the displayed date and duration.
Leave the subtotal row out of the paste.
Ignore all columns after P before checking the header and row width.
All 57 data rows have Activity text, with seven distinct labels.

| Date | Sheet rows | Earlier interval | Later interval | Shared minute |
| --- | --- | --- | --- | --- |
| 2 April | 54 and 53 | 06:18–09:58 | 09:57–11:13 | 09:57–09:58 |
| 8 April | 47 and 46 | 07:30–10:00 | 09:59–10:29 | 09:59–10:00 |

The supplied 5,827 minutes include both shared minutes twice.
End row 54 at 09:57 (219 minutes) and row 47 at 09:59 (149 minutes).
This preserves every start time and both later intervals.
Show 5,827 supplied minutes (97.12 h), two minutes trimmed and 5,825 adjusted minutes (97.08 h).
No separate operator decision is needed for these trims.

### Reconcile each represented day

For each included date load all of Andi's work, including other clients, to check availability.
Compare the adjusted intervals by start and end with Andi's timed, untagged activities on ECP's `BA-CM (MAINT)` project.
An existing ticketed activity is protected even if its project and times coincide with an input row.
Preserve matched identities and existing notes even when P differs or is omitted.
Show any difference in review so the operator can correct notes on the existing activity.
A matching manual entry is indistinguishable from an imported one, so show the existing entries and any proposed removals before accepting a replacement.

- An identical set needs no action.
- Add a new set when the date has no qualifying entries or conflicting work.
- For differences offer Replace, Append or Skip per date.
  Replace removes only unmatched qualifying entries on that date and adds missing intervals.
  Append adds only missing intervals.
  Skip leaves the date untouched.
- Test the resulting schedule against all retained work.
  Disable unsafe choices and allow Skip when no write is safe.
  Preserve other projects, all ticketed work, unscheduled work and dates absent from the paste.

### Confirm the reviewed result atomically

Use the existing owner, working day, client and period lock order and recheck the project, period scope and affected days inside the transaction.
Rebuild and compare the plan before any mutation.
Reject stale changes, including a newly occupied time slot or amended period.
Record the adjusted endpoints through the minute booking path and leave the activity’s ticket collection empty.
Roll back the batch on any failure.
A replay can report an already applied result or require a new preview, but cannot apply the same changes twice.

## Risks / Trade-offs

- A partial paste might omit valid intervals.
  Label proposed removals and require an explicit per-day decision.
- A total can differ from the sum of rounded rows.
  Show exact minutes alongside decimal hours at day and batch level.
- Sharing all of Seb's import implementation would couple distinct booking rules.
  Reuse period, time and session conventions while keeping Andi's interval comparison independent.

## Migration Plan

Use existing owners, periods, projects and activities.
No data migration is required.
Removing the entry action leaves confirmed activities accessible through Working Day.
