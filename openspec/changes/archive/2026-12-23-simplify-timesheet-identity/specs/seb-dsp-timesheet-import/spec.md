## MODIFIED Requirements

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
- **AND** preview and cancellation leave owners, days, activities, memberships and tickets unchanged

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
It SHALL resolve the trimmed uppercase number globally, require DSP ownership, preserve leading zeros and store just that number on each activity.
The backend SHALL automatically create each missing DSP ticket once on confirmation with WI Description as its summary and reuse it for all occurrences.

#### Scenario: Import Seb's December example
- **WHEN** the operator selects a single DSP period covering December 2026 and confirms the 34 data rows from Sheet1 A2:F35 on a clean destination without matching DSP tickets
- **THEN** Seb has 34 TDA2 activities on 10 dates totalling 68.00 hours with 10 automatically created DSP tickets
- **AND** ticket 1389852 accounts for 37.00 hours

#### Scenario: Same date and ticket with different amounts
- **WHEN** the operator confirms rows for 07/12/2026 with ticket 1389852, WI Description BOMi Base / GEM onboarding and modernisation and amounts 2.00 and 6.00
- **THEN** Wicket and the refreshed weekly editor show two Seb activities on 7 December with no start or end time and the supplied notes
- **AND** both carry the same DSP number, are ready and contribute their respective 2.00 and 6.00 hours once

#### Scenario: Reuse a DSP ticket
- **WHEN** a row contains wi#001 and DSP has ticket WI#001
- **THEN** only the existing DSP ticket is used and its summary and description remain unchanged
- **AND** an ambiguous DSP match prevents confirmation

#### Scenario: Reject another client's number
- **WHEN** only ECP has ticket WI#001 and two rows refer to the same new DSP work item wi#001
- **THEN** confirmation is blocked and the ECP ticket and all days remain untouched

#### Scenario: Conflicting summaries for a new ticket
- **WHEN** two rows for a missing DSP ticket supply different WI Descriptions
- **THEN** preview identifies both lines and blocks confirmation until the titles agree

#### Scenario: Preserve identical rows
- **WHEN** two identical 1.50 h rows for a previously unknown DSP ticket are confirmed on a date with no DSP work
- **THEN** one ticket and two independently tagged activities are created, contributing 3.00 hours

### Requirement: Confirm one reviewed batch
The backend SHALL revalidate the reviewed input, selected period key and version, client, boundaries and destination at confirmation and commit all new activities, days, tickets and memberships in one transaction.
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
