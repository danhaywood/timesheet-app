# Timesheet App agent policies

Conventions for AI coding agents (and humans) working in this repository.

Write Markdown prose with one sentence per source line.

Start Git, agent sessions and OpenSpec from the worktree root.
See [parallel development](docs/parallel-development.md) for branch selection and shared changes.

## Android project

See the [Android emulator workflow](docs/android-agent-workflow.md) for target selection, UI checks and troubleshooting.

- Open `android/` in Android Studio and sync the single Gradle module `:app`.
- Use Kotlin, Jetpack Compose and Material 3 under `android/app/src/main/java/com/danhaywood/timesheetapp/`.
- Run `./gradlew :app:assembleDebug :app:testDebugUnitTest` from `android/`.
  For device tests in `android/app/src/androidTest/`, run `./gradlew :app:connectedDebugAndroidTest` there with only the intended device or emulator connected.

## Verification by scope

- For Android changes, use the Android checks above.
- For backend-only changes, follow the checks in [backend](backend/) once its build exists.
  No Android SDK or emulator is required.
- For changes affecting both applications, including the [shared contract](contract/), run checks for both available builds.
- Validate affected documentation and OpenSpec changes independently of application builds.

## OpenSpec workflow guidance

- Use the local skills in `.agents/skills/`. Start with `$openspec` for routing or `$openspec-oneshot` for a resumable proposal through archive.

- OpenSpec is optional in this repository, but when it is used, follow `.agents/standards/openspec-workflow.md`.
- Keep one active OpenSpec change per worktree, commit at phase boundaries, and sync specs during archive.
- By default, have a second LLM independently run `openspec-review` after implementation and before archive. The reviewer writes `openspec/changes/<change>/review.md`; commit that report separately from implementation and do not push it unless asked.
- Keep synced specs in `openspec/specs/` and completed changes in `openspec/changes/archive/`. Commit both together and use them as context for future changes.

## Commit naming guidance

- Follow `.agents/standards/commit-messages.md` for branch naming and commit message format.
