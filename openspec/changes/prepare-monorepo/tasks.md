## 1. Separate the build roots

- [x] 1.1 Move the tracked Android module, Gradle configuration and complete wrapper into `android/` together.
  Preserve the executable bit, application ID, dependencies and module name, leaving ignored SDK, cache and IDE files untouched.
- [x] 1.2 Add short READMEs reserving `backend/` for Causeway and Maven and `contract/` for the shared contract and examples.
  Verify shared tooling remains at the root and the moved local files stay ignored.

## 2. Update developer and agent guidance

- [x] 2.1 Update `AGENTS.md`, the emulator guide and live build examples for Android Studio import, SDK discovery, Gradle commands, APK and report paths under `android/`.
  Check for affected scripts and CI paths and leave archived records unchanged.
- [x] 2.2 Document the sibling branch and worktree procedure from a shared completed revision, including checkout selection, separate active changes and coordination of shared edits.
- [x] 2.3 Align agent and workflow instructions on verification by affected project.
  Check that backend-only work needs no Android tools and shared changes cover affected builds.

## 3. Verify the move

- [x] 3.1 Use a disposable linked worktree to verify the tracked layout, independent working files and index, and checkout-local discovery of OpenSpec changes.
  Leave existing worktrees alone and remove only the disposable checkout after verification.
- [x] 3.2 In the fresh checkout use `ANDROID_HOME` without a root SDK file and run `./gradlew :app:assembleDebug :app:testDebugUnitTest` from `android/` without backend setup.
  Verify the APK and test report paths.
- [x] 3.3 Check Android Studio import of `android/`, run the connected suite on the sole intended emulator and launch the relocated APK.
  Inspect fresh Overview and Detail screenshots and verify a timeline edit still works.
