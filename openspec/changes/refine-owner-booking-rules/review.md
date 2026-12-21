# Independent review of refine-owner-booking-rules

Compared the backend at 80eaba9 with proposal baseline 864c31e and checked the tasks and manual scenarios at 2c7e6a9.
Rechecked backend correction 31c62c0 and manual scenario MT-3 at 2b5bcd7.
The working tree had no additional implementation edits.

## Regressions introduced by this change

No open regressions remain.

### Resolved P3 — Restore pre-submit validation for minute ticket links

At `backend/module-timesheet/src/main/java/com/danhaywood/timesheetapp/Activity.java:130–154`, 80eaba9 hides Add Ticket for Andi and exposes Add Ticket Minutes without the equivalent Causeway validation method.
At baseline lines 107–116, a different client's ticket, a duplicate link or a zero amount returned an action validation message.
The initial action rejected those inputs only by throwing during execution, losing the normal form validation feedback.
Commit 31c62c0 restores validation before execution in Activity.java lines 145–154.
The assertions at `backend/module-timesheet-tests/src/test/java/com/danhaywood/timesheetapp/WorkingDayTest.java:144–152` cover missing, cross-client and duplicate tickets, zero minutes and both valid and blank amounts.
MT-3 now checks the invalid amount and duplicate warnings in the form.

## Pre-existing defects

No pre-existing defects found in the reviewed scenarios.

## Verification and open questions

Strict OpenSpec validation and Git diff whitespace checks passed.
Reviewed the exact-time calculations, interval changes, persistence tests and manual pack.
The implementation run reported a successful Maven clean verify.
I did not independently rerun Maven or drive the browser.
At `backend/webapp-tests/src/test/java/com/danhaywood/timesheetapp/AdministrationTest.java:94` the operator test calls Java actions under a named interaction, while line 173 covers HTTP login and menu visibility.
The Wicket forms themselves still need the manual checks.
