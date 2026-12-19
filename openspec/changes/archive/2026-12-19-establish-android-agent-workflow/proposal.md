## Why

The starter instrumentation test checks only the application package. Before agents refine timeline gestures, they need to demonstrate that they can deploy the app, verify what it displays and diagnose a failed check outside Android Studio.

## What Changes

- Document a repeatable terminal workflow using the Gradle wrapper, Android SDK and the existing Medium Phone API 37 emulator.
- Add a Compose instrumentation test that launches the real activity and checks the visible greeting through semantics.
- Capture and inspect a screenshot of the running app independently. Document how to use test reports, the semantics tree and Logcat to diagnose failures and repeat the check.
- Record which Android Studio agent tools, Android CLI plugin features and Journeys were usable and what each adds to the baseline.

## Capabilities

### New Capabilities

- `android-agent-workflow` covers repeatable deployment, visual inspection, automated UI verification and troubleshooting by a coding agent.

### Modified Capabilities

## Impact

Affects developer documentation and `app/src/androidTest`. Uses existing Compose test dependencies. Production UI, timeline gestures, backend services and CI configuration remain outside this change.
