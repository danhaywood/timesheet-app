## Context

The [proposal](proposal.md) imports cells copied from Seb's spreadsheet into the [existing domain](../archive/2026-12-20-establish-timesheet-domain/design.md).
The sheet lacks project codes, activity identifiers and start times.
The operator can already correct activities in Wicket and inspect the result in the weekly editor.

## Goals / Non-Goals

Enable a signed-in operator to review a batch, identify errors by row and save it once.
Preserve the [half-hour rule](../archive/2026-12-21-refine-owner-booking-rules/design.md), repeated rows and explicit allocations.
Leave Andi's format, automatic corrections, file storage, Android and additional GraphQL operations out of scope.

## Decisions

### Paste a rectangular range in Wicket

Use a multiline input for tab-separated cells copied from Sheet1 in the supplied example seb-dec-2026-part-1.xlsx.
The workbook is a local reference for the paste workflow.
There is no file upload, workbook parser or file retention.
Accept one consistent width of four columns (A–D) or six (A–F), optionally preceded by the corresponding header row.
Exclude totals and preserve trailing empty fields.

| Column | Meaning | Import rule |
| --- | --- | --- |
| A | Date | Local working date for Seb |
| B | Work Item ID | Required DSP ticket number, trimmed and uppercased as text |
| C | WI Description | Required work item title, used as the summary when creating a ticket |
| D | Hours | Exact positive multiple of 0.50 hours |
| E | Days | Ignored even if rounded |
| F | Description | Activity notes, falling back to C when blank or absent |

Recommend A–F to retain distinct activity notes.
Pasting A–D instead of A–F on a later attempt can produce different notes, which the existing-day comparison will flag for review.
Accept LF and CRLF, skip blank lines and retain original line numbers.
Reject malformed rows, embedded line breaks or tabs that would split fields, and empty batches.
Parse dates strictly as day/month/year with four year digits and decimal hours using a decimal point and exact decimal arithmetic.
Reject values that would require rounding.
Trim surrounding whitespace, preserve description text and enforce storage limits for new ticket summaries and activity notes without truncation.
Display errors alongside the original row and render input as plain text.

### Bind the destination before preview

Resolve the unique active Seb owner under the operator's permissions and verify a 0.50 hour increment.
Resolve the active project with code TDA2 and verify that its client is DSP with itemised ticket policy.
Show Seb, DSP and TDA2 as fixed values in preview.
The operator supplies no project selection and the server rejects any substituted destination.
Retain owner, client and project UUIDs for confirmation and recheck them against the live catalogue.
Missing or ambiguous destinations block import.

### Resolve tickets once per DSP work item

Group rows by canonical Work Item ID for ticket lookup only.
Reuse existing DSP tickets without changing their summary or description.
An identifier found only under another client still requires a new DSP ticket.
Show each missing number and proposed summary before confirmation.
Block ambiguous matches and conflicting titles for the same new number, listing the affected lines.
On confirmation automatically create each missing DSP ticket once and share it across all matching activities.
Keep the per-row notes independent of the shared summary.

### Compare complete DSP days

Ask the operator to include all of Seb's DSP rows for each date supplied.
The sheet has no stable row ID, so matching on date and ticket alone would collapse genuine repetitions.
Compare each date's incoming rows as a multiset against Seb's existing DSP activities for that date, across DSP projects.
Include project, canonical ticket number, trimmed notes, exact duration, absence of placement and one full allocation in the comparison.
A day with no DSP work accepts all incoming rows.
Equal multisets are already present, including when reordered.
Any other existing DSP day blocks the batch and shows the existing and proposed rows together.
This also flags existing DSP work recorded against another project.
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

### Verify against the December example

On a clean destination with no matching tickets or Seb activities, Sheet1 A2:F35 yields 34 activities, 10 DSP tickets and 68.00 h over 10 dates from 1 to 14 December 2026.
Ticket 1389852 accounts for 37.00 h, including the two separate rows on 7 December.
Use synthetic test data with the same structure and totals so automated tests do not require a private workbook.
The existing demo contains Seb's DEMO-102 activity on 14 December.
Use that fixture to exercise conflict handling, and an isolated catalogue without the seeded day for the full success case.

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
