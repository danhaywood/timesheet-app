# Android agent workflow

## Purpose

Enable a coding agent to build, launch, inspect and troubleshoot the Android app on an emulator from a terminal.
## Requirements
### Requirement: Reproduce a debug run from the terminal
The repository SHALL document how to locate the SDK tools, identify and boot the intended emulator, build and test the app from `android/`, and install and launch the debug build outside the IDE.

#### Scenario: Run against the reference emulator
- **WHEN** an agent follows the guide from the repository root with the Medium Phone API 37 AVD available
- **THEN** the guide directs the agent into `android/` to run `./gradlew :app:assembleDebug :app:testDebugUnitTest` and `./gradlew :app:connectedDebugAndroidTest`
- **AND** the agent can install `app/build/outputs/apk/debug/app-debug.apk` from that directory and bring the app to the foreground on the identified emulator

#### Scenario: Configure a new worktree
- **WHEN** a checkout has no local SDK configuration
- **THEN** the guide explains how to use `ANDROID_HOME` or an ignored `android/local.properties` without relying on another checkout

#### Scenario: Ambiguous device selection
- **WHEN** multiple targets are connected
- **THEN** the guide identifies the ambiguity before deployment and explains how to isolate the intended target without changing unrelated devices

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

### Requirement: Diagnose and repeat failed checks
The guide SHALL describe how to locate test results, inspect Compose semantics, collect relevant Logcat output and repeat a failed check.

#### Scenario: Unexpected screen
- **WHEN** a screen assertion fails
- **THEN** an agent can use the guide to identify the failing assertion, compare visible nodes with the expectation, investigate launch errors and rerun the check after correction

### Requirement: Record optional tooling results
The workflow SHALL document the evaluation of Android Studio agent tools, the Android CLI plugin and Journeys without requiring them for the terminal procedure.

#### Scenario: An integration is unavailable
- **WHEN** an optional integration cannot be exercised
- **THEN** the guide records the limitation separately from verified results and the core workflow remains usable
