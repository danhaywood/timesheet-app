## ADDED Requirements

### Requirement: Identify the installed Android build

The timeline SHALL offer an accessible About action showing the installed version name, version code, build type, local update time and a short base APK identifier offline.
The dialog SHALL be dismissible without changing the day, pending selection or activity history.

#### Scenario: Identify a trial build
- **WHEN** the user opens About on a debug build
- **THEN** the dialog shows the app version and debug variant and the identifier matches the first 12 hexadecimal digits of the base APK SHA-256
- **AND** closing it returns to the previous timeline state
