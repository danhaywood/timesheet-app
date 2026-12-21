## ADDED Requirements

### Requirement: Select Seb and a DSP project
The backend SHALL restrict preview and confirmation to an authenticated operator authorised to manage Seb.
It SHALL require an active Seb owner with a 0.50 hour increment and one explicitly selected active project belonging to the itemised DSP client.

#### Scenario: Import while signed in as Dan's operator
- **WHEN** the operator whose default owner is Dan selects DSP project TDA2
- **THEN** the preview identifies Seb, DSP and TDA2 and will apply this destination to every row

#### Scenario: Reject an invalid destination
- **WHEN** Seb is missing, inactive or configured with a different increment, or the project is inactive or belongs to ECP
- **THEN** the operator sees why import is unavailable and no records are created

#### Scenario: Protect the preview
- **WHEN** an unauthorised caller requests an import or tries to confirm another session's preview
- **THEN** no private data is returned and nothing is written

### Requirement: Preview pasted rows without side effects
The import SHALL accept spreadsheet data rows with four tab-separated fields in order of date, ticket, description and hours.
It SHALL require a valid day/month/year date, nonblank textual ticket and description and positive decimal hours in multiples of 0.50.
It SHALL report all invalid rows by original line number and prevent confirmation of an invalid or empty batch.

#### Scenario: Review valid input
- **WHEN** the operator pastes two valid rows and a blank line
- **THEN** preview omits the blank line, shows both rows, daily and ticket totals, tickets to create and hours to add
- **AND** preview and cancellation leave owners, days, activities, allocations and tickets unchanged

#### Scenario: Identify input errors
- **WHEN** the input contains an impossible date, a missing ticket, a blank description, an unexpected column, zero hours and a 1.25 h duration on different lines
- **THEN** the preview identifies each affected line and reason without rounding or dropping invalid rows
- **AND** none of the otherwise valid rows can be committed

### Requirement: Preserve each supplied activity and allocation
Confirmation SHALL create a separate unscheduled activity for each new row, retaining its date, project, description as notes and exact duration.
It SHALL resolve the trimmed uppercase ticket number within DSP, preserve leading zeros and allocate the complete row duration to that ticket.

#### Scenario: Same date and ticket with different amounts
- **WHEN** the operator confirms rows for 07/12/2026 with ticket 1389852, description BOMi Base / GEM onboarding and modernisation and amounts 2.00 and 6.00
- **THEN** Wicket and the refreshed weekly editor show two Seb activities on 7 December with no start or end time and the supplied notes
- **AND** both link to one DSP ticket with respective allocations of 2.00 and 6.00 hours, both are ready and they contribute 8.00 hours once

#### Scenario: Reuse only client-scoped tickets
- **WHEN** a row contains wi#001 and both DSP and ECP have ticket WI#001
- **THEN** only the existing DSP ticket is used and its summary and description remain unchanged
- **AND** an ambiguous DSP match prevents confirmation

#### Scenario: Preserve identical rows
- **WHEN** two identical 1.50 h rows for a previously unknown DSP ticket are confirmed on a date with no DSP work
- **THEN** one ticket and two activities with separate full allocations are created, contributing 3.00 hours

### Requirement: Review existing DSP days
The import SHALL compare complete DSP days for Seb, retaining row multiplicity independently of order.
It SHALL distinguish new, already matching and differing days, skip exact matches and block confirmation when any supplied day differs from existing DSP work.

#### Scenario: Repeat a paste in a different order
- **WHEN** the same rows are pasted again in reverse order alongside a new date
- **THEN** the preview identifies the matching days and counts only the new date towards hours to add
- **AND** confirmation preserves all previously recorded identities and amounts

#### Scenario: Review a correction or partial day
- **WHEN** the operator changes an amount, selects a different DSP project or omits one of two identical rows on a supplied date
- **THEN** the preview shows the existing and proposed DSP rows for that date and requires resolution before any new date is saved
- **AND** existing work for other clients, owners and dates remains unchanged

### Requirement: Confirm one reviewed batch
The backend SHALL revalidate the reviewed input and destination at confirmation and commit all new activities, days, tickets and allocations in one transaction.
It SHALL prevent duplicate effects from repeated or concurrent confirmations and report the result.

#### Scenario: Stale preview or failed write
- **WHEN** an affected day changes incompatibly after preview, the project is retired or a later row fails during persistence
- **THEN** no part of the batch is written and the operator is told to review the input again

#### Scenario: Retry after a lost response
- **WHEN** two sessions confirm the same batch concurrently or the operator repeats an import after losing its successful reply
- **THEN** each supplied occurrence exists only once and a new preview reports zero additional hours
