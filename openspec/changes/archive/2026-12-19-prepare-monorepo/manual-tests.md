# Manual checks for the monorepo

## Setup

Use the reorganised revision, JDK 25, Android SDK 37 and a Medium Phone API 37 emulator.
Start each scenario at the Git root in a separate shell.
Use the [Android guide](../../../../docs/android-agent-workflow.md) for prerequisites, target selection and APK installation.
Keep local files and screenshots out of Git.

## MT-1 — Independent application roots

**Given** a fresh checkout without a backend build or generated contract files.

**When** inspecting the top level and opening `android/` in Android Studio.

**Then** Gradle sync succeeds and includes `:app`.
Both wrappers and the Gradle settings are under `android/`.
The root has no build entry point and retains shared docs, agent configuration and OpenSpec.
The backend and contract READMEs describe their respective roles.

Result:

## MT-2 — Reproduce a debug run from the terminal

**Given** a fresh checkout with `ANDROID_HOME` set, no local SDK file and only the reference emulator connected.

**When** following the Android guide from the root through both Gradle commands and launching the APK.

**Then** both test reports and the APK exist under `android/app/build/`.
The foreground activity is `com.danhaywood.timesheetapp/.MainActivity`.
Inspect Overview and scroll Detail to 08:00 to see the Alpha meeting at 09:00, the 10:00 gap, Admin at 10:15 and the fixed palette.
In Overview drag Alpha to the blank quarter-hour before Domestic and verify 12:15–12:30.

Result:

## MT-3 — Concurrent work in separate checkouts

**Given** a clean revision with the shared layout and a disposable detached worktree created with `git worktree add --detach <unused-path> HEAD`.

**When** renaming an active proposal directory only in the disposable checkout and staging that rename there, compare `openspec list --json`, `git status -sb` and `git diff --cached --stat` at both roots.
If starting after archive, use a disposable copy of an archived proposal under a unique active name in the test checkout instead.

**Then** only the disposable checkout reports the test change and its staged paths.
Restore the disposable checkout to its original state and remove it with `git worktree remove <unused-path>`.

Result:

## MT-4 — Choose verification for a change

**Given** a backend-only task and a shared contract task affecting both apps.

**When** checking the verification rules in `AGENTS.md` and the local OpenSpec workflow.

**Then** backend-only checks require no Android setup and the shared task calls for checks of both available builds.
Running a future Maven build is outside this change.

Result:

## Coverage

MT-1 and MT-2 check independent roots and the Android workflow.
MT-2 checks unchanged timeline behaviour.
MT-3 and MT-4 check the parallel workflow and verification rules.
The alternative after-archive procedure in MT-3 and the multiple-device safety stop in the guide are *unverified*.
