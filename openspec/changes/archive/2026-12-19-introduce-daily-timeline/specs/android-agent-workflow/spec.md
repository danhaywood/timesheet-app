## MODIFIED Requirements

### Requirement: Verify the running screen independently
The workflow SHALL include a Compose instrumentation assertion on the launched activity and independent inspection of fresh screenshots of the sample timeline.

#### Scenario: Sample timeline appears
- **WHEN** MainActivity opens the sample day on the reference emulator
- **THEN** the connected test verifies the sample date and the displayed Alpha architecture meeting from 09:00 to 10:00 through semantics
- **AND** the agent inspects fresh Overview and Detail screenshots of the morning and records whether the meeting, coffee gap, short Admin entry and palette are distinguishable

#### Scenario: Expected allocation is missing
- **WHEN** the expected meeting is absent or hidden in the initial view
- **THEN** the instrumentation check fails even if the package name, date and Alpha palette label are correct
