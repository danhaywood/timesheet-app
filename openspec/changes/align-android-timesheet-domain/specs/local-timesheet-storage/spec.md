## ADDED Requirements

### Requirement: Preserve local and server identities offline

Android SHALL retain local keys independently of owner-scoped server IDs and exact revisions for mapped records.
Offline upgrade SHALL preserve existing values, relationships and operations without inventing remote identities or allocations.

#### Scenario: Upgrade a populated database

- **WHEN** a version 10 database with linked tickets, edited catalogue details and queued changes upgrades and reopens offline
- **THEN** local IDs, links, dates, durations and catalogue details survive with unknown server references and null allocated seconds
- **AND** the upgrade creates no pending work and removes none

#### Scenario: Reopen a mapped day in an isolated test database

- **WHEN** a known empty day and a populated day with nullable notes and a revision of 9007199254740993 are stored and reopened
- **THEN** the empty day remains distinguishable from an absent date
- **AND** server IDs, the exact revision and null values survive independently of display defaults

## MODIFIED Requirements

### Requirement: Keep each interval on its recorded local date
The app SHALL create and resize timeline intervals against its displayed local calendar date with quarter-hour wall-clock endpoints within 05:00–24:00.
The app SHALL also preserve timed work outside the grid and unscheduled work with a null start and exact duration on the recorded date.
An exclusive end at 24:00 SHALL belong to that date.
Changes of device zone or daylight-saving offset SHALL preserve recorded dates and times.

#### Scenario: Save the final slot and start another day
- **WHEN** Gamma is saved from 23:45 to 24:00 on 20 December and the app launches on 21 December
- **THEN** the new day contains no carry-over from Gamma
- **AND** a repository read for 20 December returns Gamma with start 1425 and end 1440

#### Scenario: Travel across a date boundary
- **WHEN** the device zone changes while editing 20 December and the new local date is 21 December
- **THEN** the in-progress edit remains associated with the displayed 20 December day
- **AND** the user can switch to today after resolving outstanding edits without shifting earlier times or carrying Undo into the new day

#### Scenario: Edit a partially visible day
- **WHEN** a visible entry changes on a day containing unscheduled work, an early entry and a 04:45–05:15 entry
- **THEN** all three protected entries survive unchanged and each duration contributes once to applicable totals
- **AND** assigning 05:00–05:15 fails without changing the day or queue
