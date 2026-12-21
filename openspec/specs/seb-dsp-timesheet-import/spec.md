# Seb's DSP timesheet import

## Purpose

Allow an authenticated operator to preview and import Seb's pasted spreadsheet rows into DSP project TDA2 for a selected invoicing period while preserving individual activities and avoiding duplicate bookings.

## Requirements

### Requirement: Resolve Seb and DSP project TDA2
The backend SHALL restrict preview and confirmation to an authenticated operator authorised to manage Seb.
It SHALL require an active Seb owner with a 0.50 hour increment and the active TDA2 project of the itemised DSP client as the fixed destination.
It SHALL offer Import Seb on DSP invoicing periods only and require a selected DSP period for every preview and confirmation.
The view SHALL identify the client, label and inclusive dates alongside the owner and project.
The Invoicing Period property SHALL link back to the selected period before preview, during review and after confirmation.

#### Scenario: Require a DSP period
- **WHEN** an operator opens an ECP period or tries to start Seb's import without a valid DSP period
- **THEN** Seb's import is unavailable and no unscoped preview or write is possible

#### Scenario: Import while signed in as Dan's operator
- **WHEN** the operator whose default owner is Dan opens the import and pastes rows
- **THEN** the preview identifies Seb, DSP and TDA2 and applies this destination to every row without a project selector

#### Scenario: Reject an invalid destination
- **WHEN** Seb is missing, inactive or configured with a different increment, or TDA2 is missing, inactive or belongs to another client
- **THEN** the operator sees why import is unavailable and no records are created

#### Scenario: Protect the preview
- **WHEN** an unauthorised caller requests an import or tries to confirm another session's preview
- **THEN** no private data is returned and nothing is written

### Requirement: Preview pasted rows without side effects
The import SHALL accept a tab-separated range of Date, Work Item ID, WI Description and Hours, optionally followed by Days and Description, with or without the matching header.
It SHALL require a readable day/month/year date on every data line and apply booking validation only within the selected period.
Included rows SHALL have a nonblank textual Work Item ID and WI Description and positive decimal Hours in multiples of 0.50.
It SHALL ignore Days and use Description for activity notes, falling back to WI Description when the last column is absent or empty.
It SHALL report all unreadable dates and invalid included rows by original line number and prevent confirmation of an invalid or empty batch.

#### Scenario: Reject a date that cannot be classified
- **WHEN** the paste includes a missing date or 31/02/2026 alongside an eligible row
- **THEN** preview identifies the physical line and blocks confirmation

#### Scenario: Review valid input
- **WHEN** the operator pastes two valid rows and a blank line
- **THEN** preview omits the blank line, shows both rows, daily and ticket totals, tickets to create and hours to add
- **AND** preview and cancellation leave owners, days, activities, allocations and tickets unchanged

#### Scenario: Paste all six columns
- **WHEN** the operator pastes the header and a 1.00 hour row with Days of 0.13 and Description of Standups and 1 to 1 calls
- **THEN** the preview shows one activity of 1.00 hour with Standups and 1 to 1 calls as notes and the separate WI Description as the proposed new ticket summary

#### Scenario: Paste only the first four columns
- **WHEN** the operator pastes A–D without a header
- **THEN** the first row is included and each activity uses its WI Description as notes

#### Scenario: Identify input errors
- **WHEN** the input contains an impossible date and in-period lines with a blank Work Item ID, a blank WI Description, an unexpected column, zero hours and a 1.25 h duration on different lines
- **THEN** the preview identifies each affected line and reason without rounding or dropping invalid rows
- **AND** none of the otherwise valid rows can be committed

### Requirement: Preserve each supplied activity and allocation
Confirmation SHALL create a separate unscheduled activity for each new in-period row, retaining its date, project, description as notes and exact duration.
It SHALL resolve the trimmed uppercase ticket number within DSP, preserve leading zeros and allocate the complete row duration to that ticket.
The backend SHALL automatically create each missing DSP ticket once on confirmation with WI Description as its summary and reuse it for all occurrences.

#### Scenario: Import Seb's December example
- **WHEN** the operator selects a single DSP period covering December 2026 and confirms the 34 data rows from Sheet1 A2:F35 on a clean destination without matching DSP tickets
- **THEN** Seb has 34 TDA2 activities on 10 dates totalling 68.00 hours with 10 automatically created DSP tickets
- **AND** ticket 1389852 accounts for 37.00 hours

#### Scenario: Same date and ticket with different amounts
- **WHEN** the operator confirms rows for 07/12/2026 with ticket 1389852, WI Description BOMi Base / GEM onboarding and modernisation and amounts 2.00 and 6.00
- **THEN** Wicket and the refreshed weekly editor show two Seb activities on 7 December with no start or end time and the supplied notes
- **AND** both link to one DSP ticket with respective allocations of 2.00 and 6.00 hours, both are ready and they contribute 8.00 hours once

#### Scenario: Reuse only client-scoped tickets
- **WHEN** a row contains wi#001 and both DSP and ECP have ticket WI#001
- **THEN** only the existing DSP ticket is used and its summary and description remain unchanged
- **AND** an ambiguous DSP match prevents confirmation

#### Scenario: Create a DSP ticket independently of ECP
- **WHEN** only ECP has ticket WI#001 and two rows refer to the same new DSP work item wi#001
- **THEN** confirmation creates one DSP ticket WI#001 with the supplied summary and leaves the ECP ticket untouched

#### Scenario: Conflicting summaries for a new ticket
- **WHEN** two rows for a missing DSP ticket supply different WI Descriptions
- **THEN** preview identifies both lines and blocks confirmation until the titles agree

#### Scenario: Preserve identical rows
- **WHEN** two identical 1.50 h rows for a previously unknown DSP ticket are confirmed on a date with no DSP work
- **THEN** one ticket and two activities with separate full allocations are created, contributing 3.00 hours

### Requirement: Review existing DSP days
The import SHALL compare only complete in-period DSP days for Seb, retaining row multiplicity independently of order.
It SHALL distinguish new, already matching and differing days, skip exact matches and require an explicit Replace, Append or Skip decision for each differing date.
Confirm SHALL remain visible and disabled with a reason until the preview is valid, every difference has a decision and there is work to save.
The operator SHALL be able to revise decisions before confirmation, and a fresh paste SHALL clear them.

#### Scenario: Resolve several differences independently
- **WHEN** the operator selects Replace, Append and Skip on three different conflicting dates
- **THEN** the preview shows the decisions, resulting hours and tickets to apply without writing changes
- **AND** confirmation replaces only Seb's DSP activities on the first date, adds every pasted row alongside existing activities on the second and leaves the third unchanged
- **AND** the import creates no tickets used only on skipped dates and preserves shared tickets and other clients' work

#### Scenario: Unresolved or skipped differences
- **WHEN** an unresolved date remains or all input rows match or have been skipped
- **THEN** Confirm stays disabled with a reason and no changes are applied

#### Scenario: Repeat a paste in a different order
- **WHEN** the same rows are pasted again in reverse order alongside a new date
- **THEN** the preview identifies the matching days and counts only the new date towards hours to add
- **AND** confirmation preserves all previously recorded identities and amounts

#### Scenario: Review a correction or partial day
- **WHEN** the operator changes an amount or omits one of two identical rows on a supplied date
- **THEN** the preview shows the existing and proposed DSP rows for that date and requires resolution before any new date is saved
- **AND** existing work for other clients, owners and dates remains unchanged

### Requirement: Confirm one reviewed batch
The backend SHALL revalidate the reviewed input, selected period identity and version, client, boundaries and destination at confirmation and commit all new activities, days, tickets and allocations in one transaction.
It SHALL prevent duplicate effects from repeated or concurrent confirmations and report the result.

#### Scenario: Change the selected period
- **WHEN** an operator switches from Part 1 to Part 2 after resolving a conflict
- **THEN** Part 2 requires a new preview and inherits no decisions from Part 1

#### Scenario: Reject a stale period
- **WHEN** a period changes after preview or a different period is substituted at confirmation
- **THEN** the batch is rejected before creating or replacing any data and the operator must preview again

#### Scenario: Stale preview or failed write
- **WHEN** an affected day changes incompatibly after preview, the project is retired or a later row fails during persistence
- **THEN** no part of the batch is written and the operator is told to review the input again

#### Scenario: Retry after a lost response
- **WHEN** two sessions confirm the same batch concurrently or the operator repeats an import after losing its successful reply
- **THEN** the same confirmation never creates duplicates and a fresh preview never automatically appends rows to an existing day

### Requirement: Flag and ignore dates outside the selected period
Preview SHALL list excluded rows under Ignored outside period with their original line numbers, dates and count.
It SHALL show excluded hours separately when readable and identify incomplete subtotals.
Excluded rows SHALL have no effect on booking validation, included totals, ticket lookup or creation, conflict choices, day comparison or persistence.
Confirm SHALL remain visible and disabled with a reason if no work falls within the period.

#### Scenario: Paste December into Part 1
- **WHEN** the operator pastes Sheet1 A1:F35 of Seb's example into DSP 1–11 December 2026
- **THEN** the preview includes 31 rows totalling 64.00 hours and flags lines 33–35 dated 14 December totalling 4.00 hours
- **AND** the demo activity on 14 December triggers no conflict and remains unchanged on confirmation

#### Scenario: Paste December into Part 2
- **WHEN** the operator pastes the same range into DSP 12–31 December 2026
- **THEN** the preview includes three rows totalling 4.00 hours and flags lines 2–32 totalling 64.00 hours
- **AND** only 14 December requires a decision on the demo database

#### Scenario: Ignore invalid booking data outside the period
- **WHEN** a readable excluded date carries invalid hours, a conflicting ticket title or a ticket found only on that line alongside valid included work
- **THEN** the excluded row is flagged, any unreadable hours are identified, and only included work determines which tickets and activities are saved

#### Scenario: Entire paste outside the period
- **WHEN** all supplied dates are outside the selected period
- **THEN** every data row is flagged, no tickets or activities are proposed and Confirm explains that there is no work in the period
