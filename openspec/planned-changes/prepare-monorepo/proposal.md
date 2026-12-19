# Prepare the monorepo for Apache Causeway

[Roadmap](../README.md) · Outline proposal 16 of 18

## Why

Keeping Android and Apache Causeway in one repository lets us review changes to both applications and their synchronization contract together.
Each application should build and deploy independently.

## Proposed scope

- Move the Android project, including its Gradle settings and wrapper, into `android/`.
- Reserve `backend/` for the independent Maven build introduced in the next change.
- Keep the shared synchronization contract and examples in `contract/` and retain OpenSpec, agent guidance and shared documentation at the repository root.
- Update build instructions, emulator guidance, scripts and any CI paths affected by the move.

## Demonstration

Open `android/` in Android Studio and run the debug build, unit tests and connected tests from that directory without a backend.
Verify that the app launches on the emulator and behaves as it did before the move.
