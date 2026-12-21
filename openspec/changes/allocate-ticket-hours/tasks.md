## 1. Allocation calculation

- [ ] 1.1 Implement an exact decimal calculation in module-timesheet that divides whole owner increments across links in textual ticket-number order and returns the full set of shares or a reason allocation is unavailable.
- [ ] 1.2 Unit test sole, even and uneven splits for Dan and Seb, including reversed input, textual ordering, multiple spare increments, exact capacity, no links and insufficient hours.

## 2. Working-day updates

- [ ] 2.1 Add an explicit Activity operation that rechecks eligibility and applies all shares in one version-protected transaction while preserving placement, links and totals.
- [ ] 2.2 Test persistence and repeatability after reload for timed and duration-only work, version advancement on change and rollback of stale or infeasible attempts.
- [ ] 2.3 Cover manual edits, invalid increments, clearing, link changes, duration corrections and explicit replacement with tests for DSP readiness and optional ECP tickets.

## 3. Wicket administration

- [ ] 3.1 Expose the operation to authenticated operators with a description of replacement and remainder order and disable reasons for missing links or insufficient hours including the minimum and shortfall.
- [ ] 3.2 Test Wicket action availability, access controls and updated amounts and export status after allocation.
- [ ] 3.3 Update the backend README with the allocation examples and instructions for adjusting or clearing a share.
