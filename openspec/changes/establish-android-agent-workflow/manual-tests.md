# Manual tests for the Android agent workflow

## Setup

Use the starter revision with JDK 25, Android SDK 37, the Medium Phone API 37 emulator and no sample data. Open the project root in Android Studio, select the app configuration and the AVD, and use Run for an optional visual comparison (*unverified*). For terminal checks, follow [the guide](../../../docs/android-agent-workflow.md) through target selection, starting the emulator only if needed. Use a fresh terminal for each scenario. No account or database is required.

## MT-1 — Reproduce a debug run from the terminal

**Given** the sole connected device is Medium_Phone_API_37.0, boot complete and API 37.

**When** running the guide's build and test commands, then installing and launching the APK with ADB.

**Then** both Gradle invocations succeed, the unit report passes, and the resumed activity is com.danhaywood.timesheetapp/.MainActivity.

Result:

## MT-2 — Reproduce a debug run with ambiguous targets (*unverified*)

**Given** the device list includes emulator-5554 and a second target such as emulator-5556.

**When** following the guide up to the device check.

**Then** stop before deployment. Confirm that neither target was disconnected or modified. Use an isolated host or wait for the sole intended target before proceeding.

Result:

## MT-3 — Verify the running screen independently

**Given** one ready API 37 emulator and the original greeting.

**When** running both Gradle commands, opening the connected report, reinstalling and launching the app and capturing a fresh PNG as described in the guide.

**Then** both displaysGreeting and the existing useAppContext pass. Independently read “Hello Android!” in full below the status bar in the new PNG.

Result:

## MT-4 — Verify a missing greeting and diagnose and repeat failed checks

**Given** the starter screen still says “Hello Android!” and only the test expectation is changed to “Hello mismatch!” with the guide's temporary tree logging enabled.

**When** running the connected test, checking the report and collecting focused Logcat as described under Diagnose and retry.

**Then** displaysGreeting fails on “Hello mismatch!”, useAppContext passes, and TimesheetTree shows “Hello Android!”. Remove the temporary edits and rerun. Both tests must pass.

Result:

## MT-5 — Record optional tooling results

**Given** an Air session without an Android CLI skill or Journey runner and one ready emulator.

**When** checking `air-ide tool list`, `command -v android` and available Journey controls, then following the terminal guide.

**Then** the comparison distinguishes unavailable features from observed results. The terminal workflow still verifies the greeting. Running a Journey or inspecting via an installed CLI plugin remains *unverified*.

Result:

## Coverage

MT-1 and MT-2 cover terminal reproduction. MT-3 and MT-4 cover independent verification, including unchanged greeting and package behaviour. MT-4 covers diagnosis and recovery. MT-5 covers optional tools. There are no production behaviour changes.
