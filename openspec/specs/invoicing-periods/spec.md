# Client invoicing periods

## Purpose

Group work by client and inclusive working dates for timesheet imports and reporting, including months split across invoices.

## Requirements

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

### Requirement: Prevent overlapping periods for one client
The backend SHALL reject any creation or amendment that would cause two periods for one client to share a working date.
It SHALL identify the conflicting period and dates and preserve the existing periods.
It SHALL allow adjacent ranges, gaps, single-day ranges and overlapping ranges for distinct clients.

#### Scenario: Split December
- **WHEN** DSP has a period from 1 to 11 December 2026 and an operator adds 12 to 31 December for DSP and 1 to 31 December for ECP
- **THEN** all three periods are saved

#### Scenario: Reject shared endpoints and containment
- **WHEN** DSP has a period from 1 to 11 December and the operator attempts 11–31, 3–5, 1–11 or 1–31 December for DSP
- **THEN** each attempt is rejected with the original DSP period and its range identified

#### Scenario: Check both ends of an amendment
- **WHEN** DSP has 1–11 and 12–31 December and the operator extends the first to 12 December or moves the second start to 11 December
- **THEN** each amendment fails and both original ranges remain intact
- **AND** a label-only change succeeds without conflicting with its own record

#### Scenario: Concurrent creation
- **WHEN** two operators concurrently submit overlapping periods for the same client with no previous periods
- **THEN** at most one is committed and the other operator receives a conflict message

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

### Requirement: Summarise working days
The Activities menu SHALL group actions to list and create periods in a section before the timesheet actions.
A period SHALL show Working Days and Activities as tabs to the right of Identity and Metadata.
Working Days SHALL default to the calendar with a table view available.
Activities SHALL show the flat activity list.
Each owner and working date with matching work SHALL appear once with the number of activities for this client.
Selecting the day link or calendar event SHALL open the underlying working day.

#### Scenario: Separate owners and clients
- **WHEN** Dan records two DSP activities and one ECP activity and Seb records one DSP activity on the same date
- **THEN** the DSP period shows Dan with two activities and Seb with one on that date in both views
- **AND** the flat list still shows all three DSP activities

### Requirement: Navigate invoicing periods and clients
Previous Period and Next Period SHALL open the adjacent existing period for the same client in chronological order.
Change Period SHALL offer only that client's periods.
Previous Client and Next Client SHALL follow client names in case-insensitive alphabetical order, skipping clients without periods.
Change Client SHALL offer only clients with periods.
Client navigation SHALL open the period covering the original start date or the nearest date range, preferring the earlier period for equal distances.
Existing periods SHALL take priority even across gaps.
If no earlier period exists for the client and the current period starts on the first of a month, Previous Period SHALL create and open the entire preceding calendar month.
If no later period exists for the client and the current period ends on the last day of a month, Next Period SHALL create and open the entire following calendar month.
The new period SHALL use the same client and a label consisting of the English month name and year.
Directions without an existing destination or an eligible month SHALL be disabled.
Only invoking an eligible action without an existing destination SHALL create a period.
All other navigation SHALL leave stored data unchanged.

#### Scenario: Move between split and monthly periods
- **WHEN** an operator opens DSP Part 1 and selects Next Period
- **THEN** DSP Part 2 opens
- **WHEN** the operator switches to ECP with a single December period
- **THEN** ECP December opens
- **AND** switching back to DSP opens Part 1 because the ECP period starts on 1 December

#### Scenario: Skip gaps and empty clients
- **WHEN** a client with no periods sorts between two clients with periods
- **THEN** Next Client skips the empty client
- **AND** if the starting date is equally distant from two destination periods the earlier period opens

#### Scenario: Extend the only month for a client
- **WHEN** the only period is December 2026 and the operator selects Previous Period
- **THEN** November 2026 opens covering 1–30 November for the same client
- **WHEN** the operator returns to December and selects Next Period
- **THEN** January 2027 opens covering 1–31 January for that client
- **AND** revisiting either month reuses the existing period

#### Scenario: Respect partial boundaries
- **WHEN** the only period runs from 2 to 20 April
- **THEN** Previous Period and Next Period are disabled

### Requirement: Navigate from a working day to its invoicing periods
A working day SHALL link to each period covering its date for a client represented by its activities.
The links SHALL reflect the current activities and period dates without changing ownership of the day.

#### Scenario: One or more matching clients
- **WHEN** two activities on the same day fall in DSP Part 2
- **THEN** Identity shows a single Invoicing Period link to DSP Part 2
- **WHEN** the owner records an ECP activity covered by ECP December on that day
- **THEN** the Invoicing Periods collection replaces the single link and lists both periods once

#### Scenario: No matching work
- **WHEN** a working day is empty or none of its activities has a matching period
- **THEN** neither the period link nor the collection is shown
