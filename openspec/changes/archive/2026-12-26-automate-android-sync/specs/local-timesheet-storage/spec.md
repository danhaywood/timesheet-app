## MODIFIED Requirements

### Requirement: Limit storage to this installation
The app SHALL keep timesheet records in app-private storage, exclude them from Android cloud backup and device transfer, and distinguish local persistence from confirmed remote delivery.

#### Scenario: Inspect the offline build
- **WHEN** the normal app saves a timesheet
- **THEN** its storage is covered by the database exclusions and the user can see that the local save succeeded without implying server delivery

#### Scenario: Inspect local persistence after sync

- **WHEN** the server has acknowledged a booking
- **THEN** Local status confirms device persistence without claiming the device holds the only copy
