## MODIFIED Requirements

### Requirement: Verify the running screen independently
The guide SHALL distinguish first-launch setup, offline relaunch after setup and explicit debug sample launch.
It SHALL describe how to exercise setup with a disposable fixture without private credentials or a live database.
The workflow SHALL include a Compose instrumentation assertion on the launched activity and independent inspection of fresh screenshots of the sample timeline.

#### Scenario: Prepare a working installation

- **WHEN** the tester starts with a fresh disposable emulator database
- **THEN** the guide verifies setup first and explains how to complete it before running offline working-day checks

#### Scenario: Sample timeline appears
- **WHEN** MainActivity explicitly opens the isolated debug sample day on the reference emulator
- **THEN** the connected test verifies the sample date and the displayed Alpha architecture meeting from 09:00 to 10:00 through semantics
- **AND** the agent inspects fresh 50% and 150% screenshots of the morning and records whether the meeting, coffee gap, short Admin entry and palette are distinguishable

#### Scenario: Expected allocation is missing
- **WHEN** the expected meeting is absent or hidden in the initial view
- **THEN** the instrumentation check fails even if the package name, date and Alpha palette label are correct

#### Scenario: Navigate in airplane mode
- **WHEN** the tester saves an entry on yesterday’s date, uses Next and relaunches the app normally
- **THEN** the guide checks today opens without yesterday’s entry and verifies the entry through Previous and the date picker
- **AND** the tester can use Today to return to the current local day

#### Scenario: Verify durability independently of the sample
- **WHEN** the tester creates and resizes an entry on an isolated emulator in airplane mode and force-stops the app after save
- **THEN** the guide verifies the same date, project, description and times after normal relaunch without clearing app data
- **AND** the guide repeats the restart after deletion and pairs the UI check with repository assertions on UUIDs and transaction rollback
