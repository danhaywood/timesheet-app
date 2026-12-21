## 1. Parse Seb's rows

- [ ] 1.1 Define the four-column paste format and limits, parse LF and CRLF rows with source line numbers and collect field-specific errors.
- [ ] 1.2 Reuse ticket normalisation and exact owner duration rules, preserving notes, leading zeros and repeated rows.
- [ ] 1.3 Test the December examples, identical rows, blank lines, malformed dates and columns, invalid amounts, empty input and size limits.

## 2. Build a read-only preview

- [ ] 2.1 Resolve the authorised Seb owner and eligible DSP projects, validating the half-hour increment, active state and client policy.
- [ ] 2.2 Resolve existing and prospective DSP tickets without creating records and report ambiguous matches.
- [ ] 2.3 Compare complete days with existing DSP activities and compute row counts, date and ticket totals, additional hours and differences.
- [ ] 2.4 Test reordered repeats, partial days, changed allocations, other clients, other owners and absence of preview writes.

## 3. Apply the reviewed batch

- [ ] 3.1 Bind the reviewed plan to the operator and session, check expiry and revalidate identities, revisions and ticket matches at confirmation.
- [ ] 3.2 Apply new rows in one transaction using shared day, activity and allocation operations, reusing tickets and skipping matching days.
- [ ] 3.3 Verify after reload that the 2.00 h and 6.00 h example gives two ready activities, one DSP ticket and 8.00 h with no start or end.
- [ ] 3.4 Test rollback after a late failure, stale previews, concurrent first imports, lost responses and repeat confirmation.

## 4. Expose and verify the Wicket workflow

- [ ] 4.1 Add the authenticated Timesheets action with project selection, paste instructions, row errors, preview totals and side-by-side differences.
- [ ] 4.2 Implement cancel, fresh preview on input changes, explicit confirmation and a result showing added and skipped work.
- [ ] 4.3 Test anonymous and cross-session denial, cancellation and successful import in Wicket and verify the refreshed weekly editor through the existing API.
- [ ] 4.4 Document the paste format, complete-day requirement and correction workflow with a sample, then run the backend normal and demo builds and tests.
