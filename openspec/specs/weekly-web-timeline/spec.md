# Weekly web timeline

## Purpose

Show a read-only sample week in a standalone desktop browser so users can compare daily activities and project totals without a backend.

## Requirements

### Requirement: Independent browser preview
The web project SHALL launch from Gradle and provide an IntelliJ run configuration for the same preview without an Android device or running backend.

#### Scenario: Start locally
- **WHEN** the developer starts the documented browser task with the backend stopped
- **THEN** the browser displays the sample timesheet without requesting credentials

### Requirement: Compare seven days
The preview SHALL show Monday through Sunday, a shared time axis, an identifiable project palette and in-memory activities with daily and weekly durations.

#### Scenario: Inspect the sample
- **WHEN** the preview opens
- **THEN** it displays the browser's current local week with today distinguished
- **AND** each activity shows its project and aligns with its start and end times
- **AND** the displayed durations count each interval once and empty days contribute zero

### Requirement: Navigate weeks
The preview SHALL provide previous week, next week and Today controls using calendar dates.

#### Scenario: Leave and return
- **WHEN** the user moves forward a week
- **THEN** all seven dates advance seven days and the sample activities disappear
- **WHEN** the user goes back one week
- **THEN** the original activities and totals return
- **WHEN** the user navigates to an earlier week and selects Today
- **THEN** the current local week is displayed again
