## 1. Model and protect client periods

- [x] 1.1 Add the versioned InvoicingPeriod entity, fixed client association, required label and inclusive date range with calendar-month defaults.
- [x] 1.2 Implement creation and amendment with a client lock, fresh overlap query, self-exclusion and a validation message naming the conflicting period and dates.
- [x] 1.3 Test leap years, invalid and one-day ranges, gaps, adjacency, shared endpoints, duplicates, containment, edits and different clients.
- [x] 1.4 Verify persistence after reload and exercise concurrent inserts and amendments against the same client.

## 2. Expose the period in Causeway

- [x] 2.1 Add authenticated list, create and amend actions, a client collection, icon and layout with Identity and Metadata tabs.
- [x] 2.2 Show the period's activities by client and working date and test inclusive boundaries, mixed-client days, manual and imported work, multiple owners and multiple tickets.
- [x] 2.3 Seed adjacent December DSP periods and a full December ECP period through the demo persona builders and verify ordinary startup remains unseeded.
- [x] 2.4 Launch Seb's import from DSP periods, remove the unrestricted entry point and show the selected client, label and dates throughout the review.

## 3. Scope the spreadsheet preview

- [x] 3.1 Classify each date before validating booking fields and retain physical line numbers, optional headers, blank lines and paste limits.
- [x] 3.2 Display ignored dates, count and separate hours with incomplete subtotals clearly marked, and explain why Confirm is disabled for an entirely excluded paste.
- [x] 3.3 Limit ticket matching, totals, activity comparisons and Replace, Append and Skip choices to included rows.
- [x] 3.4 Test both paste widths with boundary dates, unreadable dates, malformed excluded details, tickets found only outside the period and conflicting descriptions across the cutoff.

## 4. Confirm and verify the selected period

- [x] 4.1 Bind the server-held review to period identity, revision, client and boundaries and discard decisions when switching periods.
- [x] 4.2 Lock and recheck the period before applying the transaction and test stale, substituted, concurrent and repeated confirmations with rollback.
- [x] 4.3 Verify signed-in Wicket navigation, anonymous denial and cross-session isolation, including reconstructions from bookmarks.
- [x] 4.4 Exercise the December example with 31 included rows for Part 1 and three for Part 2, verify the demo conflict only occurs for Part 2 and reconcile the combined clean import to 68.00 hours.
- [x] 4.5 Update backend setup and import guidance for creating and splitting periods and run normal and demo backend verification.
