## 1. Add optional project clients

- [x] 1.1 Extend Project and ProjectRow with a nullable client name and reuse name normalisation for grouping and suggestions.
- [x] 1.2 Export Room schema 3, implement the 2 to 3 migration and test fresh, populated and chained upgrades with allocations and aliases intact.
- [x] 1.3 Include Client in project reads, transaction checks, save recovery and refresh of existing day and Undo snapshots.
- [x] 1.4 Add an accessible optional Client field with suggestions, clearing and an explanation of its effect on earlier months.
- [x] 1.5 Test reuse, reassignment, clearing, cancellation, failed saves and offline restart.

## 2. Calculate monthly reports

- [x] 2.1 Resolve previous and current local calendar months independently of the selected timeline day and test January rollover and leap years.
- [x] 2.2 Observe committed durations grouped by project UUID within a half-open local date range, including inactive projects and entries ending at 24:00.
- [x] 2.3 Derive project rows, client groups, their project breakdowns and both combined totals from the same results.
- [x] 2.4 Test repeated entries, gaps, unassigned projects, Domestic with and without a client, project renames and client changes across months.

## 3. Build the read-only report

- [x] 3.1 Add Totals to the idle working timeline and preserve the day, zoom, visible time, palette placement and Undo on return.
- [x] 3.2 Default to the previous month and By client, provide month and view switches and preserve the selection through recreation.
- [x] 3.3 Render scrollable client and project views with accessible duration labels, full names, inactive status and clearly distinguished totals.
- [x] 3.4 Handle loading, read failure, retry, stale results, no allocations and recorded time without assigned clients.

## 4. Verify the workflow

- [x] 4.1 Exercise committed edits, reassignment, failed writes, Undo, rapid month switches and offline restart against both views.
- [x] 4.2 Test long lists and enlarged text with TalkBack and verify the debug sample remains isolated.
- [x] 4.3 Run the Android build, unit and isolated emulator tests and repeat the two-month demonstration in airplane mode.
