## MODIFIED Requirements

### Requirement: Initialise durable local records
The app SHALL store clients, projects and allocations on the device without requiring network access, an account or a backend.
Clients and projects SHALL use immutable codes and each allocation SHALL retain its client-generated activity UUID independent of display name, position and time.
An allocation SHALL reference an existing project and retain its description.
Local creation SHALL record ANDROID origin and retain it with the activity UUID across edits, Undo, Redo and restarts.

#### Scenario: Start offline on a fresh install
- **WHEN** the user opens the normal app with no prior database in airplane mode
- **THEN** the starter codes include DSP with TDA1 and TDA2, ECP with BA-CM (MNT), BA_CM (ADM), BA-CP-EINVFR, BA-CP-GRANIM, BA-CS (INCIDENTS), BA-M-ESTUIX, DP-CM-PFMAIN and DP-CP-UPGDT, HAL with HAL ADMIN and CAUSEWAY, and HOME with DOMESTIC
- **AND** Home alone starts excluded from client totals
- **AND** today contains no sample allocations

#### Scenario: Reopen an edited entry
- **WHEN** the user has Alpha and Beta assigned to DSP and creates an Alpha entry at 09:00, extends it to 10:00, changes its project to Beta and description to Review, waits for save and restarts on the same date
- **THEN** the same allocation UUID appears once at 09:00–10:00 with description Review and the original Beta project code
- **AND** both project codes remain unchanged

#### Scenario: Reopen an intentionally empty day
- **WHEN** the only entry is deleted and the user restarts after the deletion is saved
- **THEN** the day remains empty and the projects remain available

### Requirement: Keep each interval on its recorded local date
The app SHALL create and resize timeline intervals against its displayed local calendar date with quarter-hour wall-clock endpoints within 05:00–24:00.
The app SHALL also preserve timed work outside the grid with exact duration on the recorded date.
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
- **WHEN** a visible entry changes on a day containing an early entry and a 04:45–05:15 entry
- **THEN** both protected entries survive unchanged and each duration contributes once to applicable totals
- **AND** assigning 05:00–05:15 fails without changing the day or queue

#### Scenario: Keep Android capture timed and identifiable

- **WHEN** Dan creates a local activity, edits its notes and restarts
- **THEN** the same UUID, ANDROID origin and timed interval survive
- **AND** an attempt to clear its start fails without creating a pending operation
