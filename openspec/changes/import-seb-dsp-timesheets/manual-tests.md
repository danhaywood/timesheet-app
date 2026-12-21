# Manual tests for Seb's DSP import

## Setup

Use Java 21 and Maven from `backend/`.
Run `mvn -Pdemo clean verify` and then `TIMESHEET_PASSWORD=local-demo java -jar webapp/target/webapp-*-exec.jar`.
Use a fresh in-memory demo for each scenario by restarting the process.
Sign in at [Wicket](http://127.0.0.1:8080/wicket/) with `owner` and `local-demo` unless testing anonymous access.
Open **Timesheets → Import Seb's DSP Timesheet**.
Copy this tab-separated sample including its header wherever a scenario calls for the sample.

```text
Date	Work Item ID	WI Description	Hours	Days	Description
07/12/2026	00123	Development	2	0.25	Planning
07/12/2026	00123	Development	6	0.75	Implementation
```

Use **Timesheets → List Days** to inspect saved days without creating new ones.
Use **Tickets → Tickets** to check numbers and summaries.
The browser checks below are *unverified* manually.

## MT-1 — Resolve Seb and DSP project TDA2

**Given** a fresh private browser with no login, open `/wicket/import-seb`.
**When** you subsequently sign in as the demo operator and preview the sample, check the destination.
**Then** anonymous access reveals no timesheet data and the signed-in preview shows Seb, DSP and TDA2 without a project selector, even though the operator defaults to Dan.

Result:

## MT-2 — Preview pasted rows without side effects

**Given** the sample, change the first date to 31/02/2026 and the second duration to 1.25.
**When** you preview, correct both errors, preview again and cancel, inspect tickets and days.
**Then** the first preview flags lines 2 and 3 and offers no confirmation.
The corrected preview shows 8.00 hours and one proposed ticket.
After cancellation there is no DSP ticket 00123 or Seb day on 7 December.

Result:

## MT-3 — Preserve each supplied activity and allocation

**Given** the sample, paste all six columns.
**When** you preview, confirm and open Seb's day on 7 December 2026, inspect both activities.
**Then** the two unscheduled TDA2 activities have 2 and 6 hours, notes Planning and Implementation, status Ready and full allocations to one DSP ticket 00123 with summary Development.
The day totals 8.00 hours.

Result:

## MT-4 — Review existing DSP days

**Given** the demo's Seb activity for DEMO-102 on 14 December 2026, append a copy of the first sample data row with that date to the sample.
**When** you preview all three rows, compare the existing and proposed activities.
**Then** the preview identifies 14 December as different and displays DEMO-102.
Confirmation is unavailable and 7 December remains absent.

Result:

## MT-5 — Preserve identical rows and skip matches

**Given** a paste consisting of the first four columns of the first sample data row twice, without headers, preview and confirm.
**When** you paste the same pair again and then preview just one of the rows, compare the results.
**Then** the saved day has two activities with Development as notes and 4.00 hours total.
The repeat preview reports zero to add and the single-row preview flags a difference.

Result:

## MT-6 — Confirm one reviewed batch

**Given** two separately signed-in browser sessions, preview the sample in both.
**When** you confirm both previews in quick succession and refresh the day list, inspect Seb's 7 December day.
**Then** only two activities totalling 8.00 hours exist and a fresh preview proposes no further work.

Result:

## MT-7 — Reject stale input and unavailable destinations

**Given** the sample preview, change Planning to Review and click Confirm import.
**When** prompted, preview again, deactivate TDA2 through Projects in a second tab and retry confirmation.
**Then** neither confirmation saves anything and the operator sees that TDA2 must be active.

Result:

## MT-8 — Reject embedded tabs during preview

**Given** the following headerless row with two tabs inside the quoted title, copy the entire line.

```text
07/12/2026	001	"Title	1	end"	6
```

**When** you preview the paste, check the first line and available actions.
**Then** line 1 reports the embedded delimiters and confirmation is unavailable.
No one-hour activity is proposed.

Result:
