## MODIFIED Requirements

### Requirement: Manage client invoicing periods
The backend SHALL allow authenticated operators to create, list, inspect and amend persistent invoicing periods in Causeway.
Each period SHALL have a unique key of client code and start date, one fixed client, a nonblank label and inclusive start and end dates.
A start change SHALL rekey references atomically and invalidate stale previews.
Creation SHALL initially default to the current calendar month.
On both creation forms, choosing a start date SHALL default the end date to the last day of that month and the label to its English month name and year.
The operator SHALL be able to override both defaults.
The end date SHALL be on or after the start date.

#### Scenario: Default to the current month
- **WHEN** the operator starts creating a period on 10 February 2028
- **THEN** the proposed dates are 1 and 29 February 2028

#### Scenario: Choose a different start month
- **WHEN** the operator changes Start Date to 14 February 2028
- **THEN** End Date becomes 29 February 2028 and Label becomes February 2028
- **AND** saving with a custom end date and label preserves those edits

#### Scenario: Amend a custom period
- **WHEN** an operator creates a DSP period for 1–10 December 2026 and changes its label and end date to cover 1–11 December
- **THEN** reopening it shows the new label and dates under the original DSP and 1 December key

#### Scenario: Correct the start
- **WHEN** the operator moves the start to 2 December without overlap
- **THEN** the period and its references resolve under the new key and the old preview cannot commit
- **AND** a conflicting start change leaves all references and dates unchanged

#### Scenario: Reject invalid ranges
- **WHEN** the operator submits a missing client, blank label, missing date or an end date before the start
- **THEN** the period is not saved and the invalid input is identified

#### Scenario: Require authentication
- **WHEN** an anonymous caller requests period administration
- **THEN** no period data is returned and no changes are applied

#### Scenario: Create from a client
- **WHEN** an operator chooses Create Invoicing Period on a client's Invoicing Periods collection
- **THEN** the form asks for the label and dates with the current month as the default range
- **AND** saving a valid period opens it for that client without requiring a client selection

### Requirement: Select work by client and working date
A period SHALL show each activity for its client within its inclusive working dates once across owners, projects and input methods.
Membership SHALL follow the current boundaries independently of invoice issue date.
Creating or changing periods SHALL leave activities, ticket membership and working days unchanged.

#### Scenario: Work invoiced in January
- **WHEN** the operator reviews DSP 12–31 December in January with manual work by Dan on the 12th and imported work by Seb on the 31st
- **THEN** both activities appear once even if one has multiple tickets
- **AND** ECP work on those dates, DSP work on 11 December and January bookings are excluded

#### Scenario: Change the coverage of existing work
- **WHEN** the operator shortens a December period to 11 December with previously recorded work on the 14th
- **THEN** the activity disappears from that period and retains its original working day, identity and ticket numbers
