## Why

The Android Gradle project currently occupies the repository root, where agents also find shared instructions and specifications.
Bringing roadmap activity 16 forward gives Android and Apache Causeway a common starting revision so backend work can start in a separate Git worktree while Android development continues here.

## What Changes

- **BREAKING** Move the complete Android build into `android/`, which becomes the Android Studio project and the working directory for Gradle commands.
- Reserve `backend/` for an independent Java and Maven build and `contract/` for shared synchronization examples and specifications.
- Keep shared documentation, agent configuration and OpenSpec at the repository root.
- Document how to start a separate backend branch and worktree from the completed reorganisation, with one active OpenSpec change per checkout.
- Scope verification to the affected applications so backend-only work can proceed without an Android SDK or emulator.
- Verify the existing Android build, tests and sample timeline after relocation.

## Capabilities

### New Capabilities

- `monorepo-workflow` defines independent project roots, shared files and concurrent development in separate worktrees.

### Modified Capabilities

- `android-agent-workflow` moves the documented debug, test and deployment procedure to the Android project directory.

## Impact

This changes tracked paths, IDE setup, local SDK discovery, agent guidance and the emulator guide.
The application ID, module name, dependencies and timeline behaviour stay unchanged.
The Causeway application, contract design, synchronization and creation of a permanent backend worktree remain separate activities.
