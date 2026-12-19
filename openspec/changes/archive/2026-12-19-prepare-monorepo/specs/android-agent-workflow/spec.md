## MODIFIED Requirements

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
