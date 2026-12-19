# Timesheet App agent policies

Conventions for AI coding agents (and humans) working in this repository.

Write Markdown prose with one sentence per source line.

## Android project

See the [Android emulator workflow](docs/android-agent-workflow.md) for target selection, UI checks and troubleshooting.

- The single Android module is `:app`. Use Kotlin, Jetpack Compose and Material 3 under `app/src/main/java/com/danhaywood/timesheetapp/`.
- Run `./gradlew :app:assembleDebug :app:testDebugUnitTest` from the repository root. For device tests in `app/src/androidTest/`, run `./gradlew :app:connectedDebugAndroidTest` with a connected device or emulator.

## OpenSpec workflow guidance

- Use the local skills in `.agents/skills/`. Start with `$openspec` for routing or `$openspec-oneshot` for a resumable proposal through archive.

- OpenSpec is optional in this repository, but when it is used, follow `.agents/standards/openspec-workflow.md`.
- Keep one active OpenSpec change at a time, commit at phase boundaries, and sync specs during archive.
- By default, have a second LLM independently run `openspec-review` after implementation and before archive. The reviewer writes `openspec/changes/<change>/review.md`; commit that report separately from implementation and do not push it unless asked.
- Keep synced specs in `openspec/specs/` and completed changes in `openspec/changes/archive/`. Commit both together and use them as context for future changes.

## Commit naming guidance

- Follow `.agents/standards/commit-messages.md` for branch naming and commit message format.
