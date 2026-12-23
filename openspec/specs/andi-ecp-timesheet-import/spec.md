# Andi's ECP timesheet import

## Purpose

Allow an operator to review and import Andi's timed activities for an ECP invoicing period while preserving exact minutes, activity notes and unrelated bookings.

## Requirements

### Requirement: Start an import for Andi from an ECP period
The backend SHALL offer Import Andi to authorised operators on ECP invoicing periods only.
The backend SHALL select ECP's existing active project by immutable code `BA-CM (MNT)` regardless of its display name, without requiring a project or ticket selection.
The view SHALL identify Andi and the fixed project and link back to the selected invoicing period.
The backend SHALL require an active Andi owner configured for whole minutes.

#### Scenario: Operator works on Andi's behalf
- **WHEN** an operator linked to Dan starts Import Andi from ECP April 2026
- **THEN** the owner is Andi and the project is BA-CM (MAINT) with code BA-CM (MNT), even when ECP has no tickets
- **AND** the operator can return to ECP April 2026 using the period property

#### Scenario: Invalid destination
- **WHEN** the period belongs to DSP, ECP's BA-CM (MAINT) project is missing or inactive, or Andi is unavailable
- **THEN** the backend prevents import and identifies the invalid destination without creating records

### Requirement: Review pasted dates within the selected period
The operator SHALL be able to paste columns A–P or A–D inline as tab-separated cells with or without a header.
The import SHALL read Date, From, To and Duration from A–D and Activity from P when supplied.
It SHALL preserve empty column positions and ignore the contents of E–O and any columns after P, including their headers.
The import SHALL accept ISO dates, ignore blank lines, preserve physical line numbers and accept rows in any date order.
It SHALL report unreadable dates as blocking errors and list dates outside the inclusive period separately by line, date and count.
Excluded rows SHALL have no effect on interval validation, conflicts, included totals or writes.
Preview and cancellation SHALL leave the stored timesheet unchanged.

#### Scenario: Reuse a larger timesheet
- **WHEN** an April paste includes 31 March with invalid times, 1 April, 30 April and 1 May
- **THEN** only the April rows contribute to the plan
- **AND** the March and May rows appear under Ignored outside period without blocking otherwise valid work

#### Scenario: Unknown or absent dates
- **WHEN** a data line has a blank date or 2026-04-31
- **THEN** its line number and date error are visible and confirmation is blocked

#### Scenario: Nothing to import
- **WHEN** the paste is empty, header-only or entirely outside the period
- **THEN** Confirm is unavailable with an explanation and no working day is created

### Requirement: Preserve the Activity label as notes
The review SHALL display column P with its original interval and save its trimmed text as notes on new activities.
The import SHALL retain internal spacing and treat ticket-like references as text.
Missing or blank Activity text SHALL leave new notes empty.
Matching SHALL remain independent of notes and preserve existing notes on repeat imports.

#### Scenario: Keep the activity description with its interval
- **WHEN** the operator pastes Sheet1 A1:P58 from the April workbook
- **THEN** the 09:50–11:59 interval on 29 April has notes "ESPCWY-43 Command Replay Tooling"
- **AND** the 05:55–09:30 interval on that date has notes "CAUSEWAY-3996/3997 Layout Patching"
- **AND** both use BA-CM (MAINT) without creating or linking tickets

#### Scenario: Paste times alone
- **WHEN** the operator pastes only A–D for a new interval
- **THEN** the activity has empty notes
- **AND** repeating an A–D paste for a previously imported interval preserves any recorded notes

### Requirement: Validate clock intervals and elapsed duration
The import SHALL parse From and To as whole-minute clock times and Duration as elapsed hours and minutes in HH:mm format.
It SHALL require a positive same-day interval using the working day's midnight end convention.
It SHALL compare a readable Duration with elapsed time from the original endpoints before applying any adjustment.
A discrepancy SHALL produce a line-specific warning without blocking confirmation or requiring an override.
The import SHALL use elapsed time from From and To as the basis for trimming, matching, totals and booking.
For consecutive included intervals on the same date in chronological order with strictly increasing starts and ends, the import SHALL automatically trim an overlap of exactly one minute by moving the earlier end to the later start.
The review SHALL show the original lines, changed endpoints, supplied, elapsed and adjusted totals and minutes trimmed.
The import SHALL use the adjusted intervals for matching, overlap checks and recording while preserving the original paste for editing.
It SHALL flag unreadable dates, times or durations, duplicates, contained intervals, equal starts and larger overlaps by original line and block confirmation until corrected.
It SHALL never automatically trim stored work.

#### Scenario: Inconsistent duration
- **WHEN** a line gives 05:55 to 09:30 with Duration 03:34
- **THEN** the preview warns on that line and shows supplied 03:34 and elapsed 03:35
- **AND** the operator can confirm an otherwise valid batch without editing the cells
- **AND** the activity and totals use 215 minutes

#### Scenario: Apply a warning before trimming
- **WHEN** 07:30–10:00 has Duration 02:29 and the next interval starts at 09:59 and ends at 10:29
- **THEN** the preview warns that the original elapsed time is 150 minutes and separately shows one minute trimmed
- **AND** the first activity ends at 09:59 with 149 minutes

#### Scenario: Allow touching intervals
- **WHEN** 10:00–10:26 and 09:30–10:00 appear in reverse order on the same date
- **THEN** both are accepted as separate activities
- **AND** adding a duplicate or a row from 09:59 to 10:05 blocks confirmation

#### Scenario: Automatically trim both one-minute overlaps in the April export
- **WHEN** the operator pastes the April sample including its header and 57 intervals
- **THEN** the review shortens row 54 on 2 April from 09:58 to 09:57 and row 47 on 8 April from 10:00 to 09:59, leaving rows 53 and 46 unchanged
- **AND** it shows 5,827 supplied minutes (97.12 h), two minutes trimmed and 5,825 adjusted minutes (97.08 h) without requiring manual correction
- **AND** confirming on a clean destination records 57 activities on 23 dates with 5,825 booked minutes and no ticket links
- **AND** repeating the original paste in reverse order matches all 57 activities without trimming another minute

#### Scenario: Protect a one-minute entry
- **WHEN** a one-minute interval duplicates another entry or is contained within it
- **THEN** confirmation is blocked and neither interval is discarded

#### Scenario: Reject invalid times
- **WHEN** included rows have a missing endpoint, nonzero seconds, invalid minutes or a 23:30–01:00 interval
- **THEN** the operator sees the offending lines and no part of the batch is saved

### Requirement: Resolve differences without overwriting unrelated work
For each included date the import SHALL compare Andi's timed, untagged BA-CM (MAINT) activities against the adjusted intervals by start and end, independently of order.
It SHALL show matches, additions and proposed removals, preserve exact matches and require explicit decisions for differing existing sets or conflicts.
Replace SHALL remove only unmatched entries within that comparison and add missing intervals.
Append SHALL add only missing intervals and Skip SHALL leave the date unchanged.
The importer SHALL prevent overlaps with all retained timed work for Andi, including other clients.
It SHALL preserve other owners, unrelated work and dates absent from the paste.

#### Scenario: Repeat the same paste
- **WHEN** the same intervals are pasted in reverse order after confirmation
- **THEN** they are reported as already recorded and Confirm is disabled because no change remains

#### Scenario: Correct one day and extend another
- **WHEN** the operator chooses Replace for a corrected time on 28 April and Append for a new interval alongside an exact match on 29 April
- **THEN** the preview shows the specific removal on 28 April and only the missing additions on both dates
- **AND** the existing match retains its identity and notes

#### Scenario: Protect retained bookings
- **WHEN** a supplied interval overlaps Andi's work on another project or a ticketed BA-CM (MAINT) activity
- **THEN** neither Replace nor Append can overwrite that work
- **AND** Skip permits other valid days to proceed

### Requirement: Preserve exact minutes without tickets
The import SHALL create one timed activity per accepted new interval on ECP's `BA-CM (MAINT)` project.
It SHALL leave membership empty and create no tickets.
It SHALL sum exact minutes before rounding each daily and batch total to the nearest 0.01 hour.
Review and confirmation SHALL distinguish work added from matched, skipped and excluded rows.

#### Scenario: Reconcile 29 April 2026
- **WHEN** the operator confirms 09:50–11:59 with 02:09 and 05:55–09:30 with 03:35 for 2026-04-29 on an empty day
- **THEN** Andi's day contains the two original intervals with 129 and 215 minutes on BA-CM (MAINT) with no tickets
- **AND** the 20-minute gap remains empty and the day reports 344 minutes as 5.73 h

#### Scenario: Round after summing
- **WHEN** 2026-04-28 contains 03:42–05:10, 05:27–06:48, 09:05–09:57 and 09:59–10:27
- **THEN** the four activities total 249 minutes or 4.15 h
- **AND** including the 344 minutes on 29 April gives a batch total of 593 minutes or 9.88 h

### Requirement: Confirm a private review once
The import SHALL bind the review to the authenticated operator and session and keep pasted data out of bookmarks.
Only a valid, unexpired review with resolved decisions and pending changes SHALL enable Confirm.
A revised paste SHALL clear prior decisions and the operator SHALL be able to revise each choice before confirmation.
Confirmation SHALL revalidate the input, period, owner, destination and affected days, then apply all changes atomically without duplicate effects.

#### Scenario: Edit and cancel
- **WHEN** the operator starts editing a reviewed paste
- **THEN** Confirm cannot save the previous review during the edit
- **AND** cancelling the edit restores the prior review while cancelling the review discards it without writing

#### Scenario: Stale or unauthorised review
- **WHEN** another session tries to open the review, 15 minutes elapse, the period is amended, the destination changes or someone edits an affected day
- **THEN** confirmation of the old review cannot change any records
- **AND** another session cannot read the pasted cells

#### Scenario: Retry and rollback
- **WHEN** two confirmations race or the operator retries after losing a response
- **THEN** each approved addition and replacement is applied at most once
- **AND** a failure partway through the transaction leaves all original activities and memberships intact
