# Activity 20 manual tests

## Setup

From `backend/` use Java 21 and run `mvn -Pdemo clean verify`.
Start the disposable application with `TIMESHEET_PASSWORD=local-demo java -jar webapp/target/webapp-*-exec.jar`.
Open [Wicket](http://127.0.0.1:8080/wicket/) and sign in as `owner` with `local-demo`.
Restart for a fresh in-memory database before each scenario.
Open periods via **Activities → Invoicing Periods**.
Use **Import Seb → Preview**, paste the cells and choose **OK**.
Where the example is requested, copy Sheet1 A1:F35 including the header from [Seb's workbook](../archive/2026-12-21-import-seb-dsp-timesheets/seb-dec-2026-part-1.xlsx).
Expectations marked *unverified* have automated coverage or inspection only.

## MT-1 — Period administration and demo seeding

**Given** the fresh demo, visit Wicket in a private window before signing in.
**When** you sign in and list periods, open each client's periods.
**Then** anonymous users see the login form.
The signed-in list has DSP December 2026 Parts 1 and 2 covering 1–11 and 12–31 December and ECP covering 1–31 December.
Only DSP offers Import Seb.
The client collections and the absence of Import Seb on ECP are *unverified* manually.

Result:

## MT-2 — Monthly defaults and non-overlap (*unverified*)

**Given** the demo with two DSP periods, choose **Activities → Create Invoicing Period**.
**When** you inspect the dates and attempt DSP 11–16 December 2026, then create a single day for DSP on 1 January 2027, inspect the results.
**Then** defaults cover the current month, the overlapping range identifies a conflicting DSP period and the adjacent single day saves.
Amending Part 1 to end on 12 December is rejected and changing its label alone succeeds.

Result:

## MT-3 — Period membership (*unverified*)

**Given** the demo's Dan and Seb DSP activities and Andi ECP activity on 14 December, inspect DSP Part 2.
**When** you amend its start to 15 December, inspect the period and the original days through **Activities → List Days**.
**Then** Dan and Seb appear once each before the amendment and disappear afterwards.
Andi appears only in ECP.
The three original working days and activities are unchanged.

Result:

## MT-4 — Resolve Seb, exclude out-of-period work and save

**Given** DSP Part 1, paste the following rows with tabs between cells.

```text
07/12/2026	NEW-1	Title	2
14/12/2026	NEW-2	Title	4
```

**When** you preview and confirm, inspect the summary and ticket list.
**Then** the destination shows Seb, DSP, TDA2, Part 1 and its dates.
Line 2 is ignored with four hours, no conflict blocks confirmation and only the two-hour row and NEW-1 are saved.
Reopen DSP Part 2 and preview the same paste.
Only 14 December requires a conflict decision.

Result:

## MT-5 — Preview validation and empty imports (*unverified*)

**Given** DSP Part 1, paste these rows.

```text
14/12/2026	EXCLUDED	Title	bad
31/02/2026	UNKNOWN	Title	1
```

**When** you preview, then preview again with only the first line, inspect Confirm.
**Then** the first preview reports the impossible date on line 2 and flags line 1 with an incomplete ignored subtotal.
The second preview disables Confirm because the period has no included work.
Neither creates tickets.

Result:

## MT-6 — Reuse the full sheet and resolve conflicts (*unverified*)

**Given** a fresh demo, preview the December example in Part 1.
**When** you confirm Part 1, then preview the identical range in Part 2 and select Replace for 14 December, check both previews before confirming.
**Then** Part 1 includes 31 rows and 64 hours and ignores lines 33–35 totalling four hours.
Part 2 includes three rows and four hours and ignores lines 2–32 totalling 64 hours.
Only Part 2 replaces Seb's demo work.
After both confirmations Seb has 34 activities totalling 68 hours across the two periods.
Repeating either paste shows no additions and leaves all allocations intact.

Result:

## MT-7 — Reject stale and cross-session reviews (*unverified*)

**Given** the example previewed in Part 1, copy its bookmark into another signed-in private session.
**When** you amend Part 1 in the second session to end on 10 December and confirm the first session's preview, check the result.
**Then** the second session cannot access the pasted data or decisions.
Confirmation rejects the stale period and creates no days, activities or tickets.
Reopen the period and preview again to use the new boundaries.

Result:

## MT-8 — Concurrent period changes (*unverified*)

**Given** two signed-in browser sessions, prepare HAL periods for 1–12 and 12–31 December 2026.
**When** you submit both at the same time and reload the period list, inspect the saved ranges.
**Then** only one HAL period saves and the other submission reports the overlap.
The DSP and ECP periods remain unchanged.

Result:

## MT-9 — Working day summaries and calendar

**Given** the fresh demo, open DSP December 2026 Part 2.
**Then** the right-hand tab group opens on Working Days in Calendar view.
Navigate to December 2026 if necessary and check that Dan and Seb each have one activity on 14 December.
Import Seb appears at the top of the period above both tab groups.
**When** you select Activities, the flat list appears and Import Seb stays visible.
**Then** returning to Working Days displays both calendar events again.
**When** you click Seb's event, his Working Day opens for 14 December.

## MT-10 — Reopen a summary after amending a period (*unverified*)

**Given** DSP December Part 2, select Table on Working Days, open Seb's summary using the first-column icon and bookmark it.
**When** you amend the period to start on 15 December, the 14th disappears from both collections.
**Then** reopening the saved summary shows zero matching activities and the original working day is unchanged.

## MT-11 — Open the weekly editor from a period

**Given** a demo built with `-Pdemo,editor`, open DSP December Part 1 on a date outside that period.
**When** you choose **Dan's Timesheet**, the editor opens the week starting Monday 30 November 2026 for Dan in the demo.
**Then** the full week is available, including dates outside the period.

## MT-12 — Navigate periods and clients

**Given** DSP December 2026 Part 1, use Next Period to open Part 2.
**When** you choose Next Client, ECP December opens without Import Seb.
**Then** Previous Client returns to DSP Part 1 because ECP December starts on the 1st.
Use Change Period to select DSP Part 2 and confirm with OK.
Use Previous Period to return to Part 1.
Use Change Client to select ECP and confirm that ECP December opens.

## MT-13 — Grouped menus and return link

**Given** a signed-in operator, open **Clients, Projects & Tickets**.
Check that clients, projects and tickets each have a section containing their list and create actions.
**When** you open **Activities**, the invoicing period section precedes the timesheet section.
Select **Invoicing Periods**, open DSP December Part 1 and choose **Import Seb**.
**Then** selecting the **Invoicing Period** property opens the same DSP period.

## MT-14 — Follow a working day's period links

**Given** the demo, open DSP December Part 2 and select Seb's calendar event on 14 December.
**Then** Invoicing Period in Identity opens DSP December Part 2 again.
**When** you add an hour of ECP work to Dan's existing 14 December day, inspect Dan's Working Day.
**Then** Invoicing Periods under Time lists DSP Part 2 and ECP December once each.
Select the ECP row's icon and check that ECP December opens.
