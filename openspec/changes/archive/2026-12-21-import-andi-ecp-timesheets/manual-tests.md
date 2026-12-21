# Manual checks for Andi's ECP timesheet

## Setup

Start the [demo backend](../../../../backend/README.md) with the weekly editor packaged and sign into Wicket as `owner` with `local-demo`.
Use a fresh in-memory database for each scenario unless indicated.
For April scenarios, use **Activities → Create Invoicing Period** for ECP, label April 2026, 1–30 April 2026 inclusive.
Open that period and choose **Import Andi**.
Copy [Sheet1 A1:P58](ahuber-apr2026.xlsx) for the full example.
Enter other examples in Excel using ISO dates, whole-minute times and tab-separated columns A–D, then paste into **Spreadsheet cells** and choose **OK**.
Checks labelled *unverified* have not been exercised through the running browser.

## MT-1 — Start on behalf of Andi

**Given** the demo ECP period for December 2026 and DSP December Part 1.

**When** the operator opens ECP and selects **Import Andi**.

**Then** the page identifies Andi and BA-CM (MAINT), links back to ECP and offers no project or ticket picker.
DSP offers **Import Seb** instead.
As a separate check, deactivate BA-CM (MAINT) and preview 2026-12-21 09:00–10:00 with 01:00.
The active project error prevents confirmation (*unverified*).

Result:

## MT-2 — Review and confirm the April workbook

**Given** an empty ECP April period.

**When** the operator pastes the full example and chooses **OK**.
Repeat the preview with the range extended through column R, adding sample text in Q and R (*unverified* in the browser).
Both previews should have identical notes, warnings and totals.

**Then** the summary shows 57 intervals on 23 dates and 5,827 supplied and elapsed minutes.
Lines 54 and 47 end at 09:57 and 09:59 after trimming one minute each.
The adjusted total is 5,825 minutes (97.08 h).

**When** the operator confirms, pastes the same cells again and follows the period link.

**Then** 57 activities were saved and all 57 match on repeat with Confirm disabled.
Working Days shows 23 events in April.
Clicking the 29 April event opens Andi's day directly with no missing bookmark page.
The entries are 05:55–09:30 with CAUSEWAY-3996/3997 Layout Patching and 09:50–11:59 with ESPCWY-43 Command Replay Tooling.
The total is 5.73 h with zero allocated hours.
In **Dan's Timesheet**, select Andi and check the same intervals and empty ticket lists (*unverified* in the browser).

Result:

## MT-3 — Period boundaries and errors (*unverified*)

**Given** April and a paste with the header Date, From, To, Duration, a blank line and these rows.

```text
2026-03-31	bad	bad	bad
2026-04-01	09:00	10:00	01:00
2026-04-30	23:59	00:00	00:01
2026-05-01	bad	bad	bad
```

**When** the operator previews the cells.

**Then** lines 3 and 6 are ignored and the included total is 61 minutes.
Pasting only the excluded dates blocks Confirm.
Changing the first date to 2026-04-31 reports the unreadable date and blocks the batch.

Result:

## MT-4 — Duration warning and invalid overlaps (*unverified*)

**Given** an empty ECP April period.

**When** the operator previews 2026-04-08 09:59–10:29 with 00:30 and 07:30–10:00 with 02:29 in that order.

**Then** line 2 warns of 150 elapsed minutes before trimming to 149 and Confirm is available.
Changing 09:59 to 09:58, duplicating an interval or entering a reversed interval blocks the batch.
With just the first row, confirmation creates one unticketed activity with empty notes.

Result:

## MT-5 — Review changes and preserve matches

**Given** the full April example confirmed on a clean period.

**When** the operator pastes 2026-04-28 17:00–18:00 with 01:00 and 2026-04-29 05:56–09:30 with 03:34.

**Then** Confirm requires decisions.
Choose Append for the 28th and Replace for the 29th, where Append is unavailable.
Review two additions and two removals.
Revise the cells to include 09:50–11:59 on the 29th with 02:09 and repeat the decisions (*unverified*).
Only the 05:55 entry should now be removed.
Confirm and check the existing 09:50 notes and all four original entries on the 28th remain (*unverified*).

Result:

## MT-6 — Protect unrelated work (*unverified*)

**Given** the demo ECP December period with ticket DEMO-103 on 14 December.

**When** the operator previews 05:55–09:30 with 03:35 for both 14 and 15 December 2026.

**Then** only Skip is available for the 14th.
Confirming after Skip adds the 15th without changing the existing ticket or allocation.

Result:

## MT-7 — Inline edits, cancellation and privacy

**Given** a preview of the full April example on a clean period.

**When** the operator edits the cells, enters invalid text and clicks the inline Cancel.

**Then** Confirm is unavailable while editing and the original cells and preview return after cancellation.
Open the bookmark in another signed-in private session and check the cells are inaccessible (*unverified*).
Cancel the original review and check that no activities exist and the old bookmark is unavailable (*unverified*).

Result:

## MT-8 — Stale review and retry (*unverified*)

**Given** an empty April period and a preview of the full example.

**When** another operator amends the period end to 29 April before confirmation.

**Then** the old review cannot write any activities.
Repeat separately with a 16-minute delay or with a new overlapping booking before confirming.
In a fresh run, submit Confirm twice and check there are only 57 activities.
For deterministic late failure and rollback, run the AndiImportTest integration suite.

Result:

## MT-9 — Calendar follows the invoicing period

**Given** the demo periods and an empty ECP April 2026 period.

**When** the operator opens April and views Working Days.

**Then** the month is April 2026 with 30 enabled dates, even before importing.
After importing the full example, returning via the period link shows the 23 April events without using calendar arrows.

**When** the operator opens DSP December Part 1, selects Next Period and then Previous Period.

**Then** the enabled dates change from 1–11 December to 12–31 December and back to 1–11 December.

Result:

## MT-10 — Create adjacent months

**Given** the demo ECP client with only December 2026.

**When** the operator selects Previous Period, Next Period and Next Period again.

**Then** the page and calendar show November 2026, December 2026 and January 2027 respectively.
November covers 1–30 November and January covers 1–31 January.
Going back to December and forward again opens the same January bookmark.

Result:

## MT-11 — Create an invoicing period directly from a client

**Given** the demo ECP client with only December 2026, open it from **Clients, Projects & Tickets → Clients**.

**When** the operator selects **Create Invoicing Period** on the **Invoicing Periods** collection.

**Then** the form shows a label and the current month's start and end dates without a client selector.
Change Start Date to 1 April 2026 and check that End Date becomes 30 April 2026 and Label becomes April 2026.
Choose OK.
The new ECP period opens with the April calendar.

Result:

## MT-12 — Override the suggested month

**Given** the demo ECP client with only December 2026.

**When** the operator chooses **Activities → Create Invoicing Period**, selects ECP and sets Start Date to 14 February 2028.

**Then** End Date becomes 29 February 2028 and Label becomes February 2028.
Change End Date to 20 February 2028 and Label to Custom February, then choose OK.
The new ECP period opens with the custom label and dates 14–20 February 2028.

Result:
