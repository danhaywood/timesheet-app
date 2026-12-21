## Context

The [proposal](proposal.md) imports Seb's four-column spreadsheet into the [existing domain](../archive/2026-12-20-establish-timesheet-domain/design.md).
The sheet lacks project codes, activity identifiers and start times.
The operator can already correct activities in Wicket and inspect the result in the weekly editor.

## Goals / Non-Goals

Enable a signed-in operator to review a batch, identify errors by row and save it once.
Preserve the [half-hour rule](../archive/2026-12-21-refine-owner-booking-rules/design.md), repeated rows and explicit allocations.
Leave Andi's format, automatic corrections, file storage, Android and additional GraphQL operations out of scope.

## Decisions

### Paste a rectangular range in Wicket

Use a multiline input for tab-separated data rows copied from the spreadsheet, with a four-column example above it.
Pasting needs no workbook parser or file retention.
The operator excludes headers and totals.
Accept LF and CRLF, skip blank lines and retain original line numbers.
Reject malformed rows, embedded line breaks or tabs that would split fields, and empty batches.
Parse dates strictly as day/month/year with four year digits and decimal hours using a decimal point and exact decimal arithmetic.
Reject values that would require rounding.
Trim surrounding whitespace, preserve internal description text up to the existing Notes limit and treat ticket numbers as text throughout.
Display errors alongside the original row and render input as plain text.

### Bind the destination before preview

Resolve the unique active Seb owner under the operator's permissions and verify a 0.50 hour increment.
Offer an explicit choice of active projects for the DSP client with itemised ticket policy.
The demo project TDA2 is an example only.
Neither the operator's default owner nor the description identifies the destination reliably.
Retain owner, client and project UUIDs for confirmation and recheck them against the live catalogue.
Missing or ambiguous destinations block import.

### Compare complete DSP days

Ask the operator to include all of Seb's DSP rows for each date supplied.
The sheet has no stable row ID, so matching on date and ticket alone would collapse genuine repetitions.
Compare each date's incoming rows as a multiset against Seb's existing DSP activities for that date, across DSP projects.
Include project, canonical ticket number, trimmed notes, exact duration, absence of placement and one full allocation in the comparison.
A day with no DSP work accepts all incoming rows.
Equal multisets are already present, including when reordered.
Any other existing DSP day blocks the batch and shows the existing and proposed rows together.
This also catches re-pasting the same data against another project.
Leave other clients and dates outside the paste untouched.
To correct a difference, edit existing activities explicitly or revise the source and preview again.
This conservative policy avoids silently appending corrections or replacing manual edits.
It does not track import history after all activities have been deleted.

### Confirm the reviewed plan atomically

Use a Wicket preview with a server-held plan bound to the operator and session.
Discard it on cancellation or expiry and require a fresh preview after input changes.
Preview uses read-only day lookups because Open Day can persist an empty day.
Show source totals separately from hours to add, with counts of new and existing activities and client ticket matches.

Confirm in one backend transaction, locking Seb and the DSP client in a consistent order and checking affected day identities and revisions, catalogue state and ticket matches again.
Repeat the comparison before writing.
An already applied batch can return an unchanged result.
Any other change to the reviewed plan requires another preview.
Rely on day uniqueness, ticket uniqueness and optimistic versions to catch competing writes, rolling back the entire batch on failure.
Use the same canonical ticket lookup as the editor and reuse a newly created ticket across rows within the transaction.
Create missing days only for new activities, use WorkingDay.addEntry with no start and Activity.addTicket with the full amount.
Store the description on the activity and preserve existing shared ticket details.
Return committed counts and totals after success.
Separate GraphQL submissions per row would allow partial imports.

## Risks / Trade-offs

- Pasted spreadsheet formatting can lose leading zeros.
  Show the imported number in preview and advise operators to copy the displayed ticket as text.
- A partial day can look like a correction.
  Show both sets of rows and instruct the operator to supply the complete DSP day.
- Large pastes can exceed request or session limits.
  Set documented size and row limits, fail visibly without truncation and allow splitting at day boundaries.

## Migration Plan

No new persistent tables are required.
Deploy the Wicket action with the backend and verify against disposable demo data.
Removing the action leaves committed activities and tickets available through ordinary administration.
