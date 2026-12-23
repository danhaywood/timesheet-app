## MODIFIED Requirements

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
