# Check the Android app from a terminal

Run these blocks in order from the repository root in zsh or bash. Stop at a failed check. Keep logs and screenshots outside the repository.

## Locate the tools

The Gradle daemon criteria request JDK 25. Use a local JDK 25 installation (on macOS try `/usr/libexec/java_home -V` or check SDKMAN). The example uses the reference machine's SDKMAN version. For a fresh checkout without `local.properties`, set `ANDROID_HOME` to the SDK path from Android Studio's SDK Manager instead of using the sed line. Install platform 37, platform-tools, the emulator and an API 37 system image through SDK Manager if missing.

```sh
export JAVA_HOME="$HOME/.sdkman/candidates/java/25.0.4-tem"
export ANDROID_HOME="$(sed -n 's/^sdk.dir=//p' local.properties)"
adb="$ANDROID_HOME/platform-tools/adb"
emulator="$ANDROID_HOME/emulator/emulator"
"$JAVA_HOME/bin/java" -version
./gradlew --version
"$emulator" -list-avds
"$adb" devices -l
```

## Select one emulator

Use Device Manager to create a Medium Phone API 37 AVD if needed. Reuse it if already running. Otherwise, run this in another terminal with the same SDK variables and keep it open.

```sh
"$emulator" -avd Medium_Phone_API_37.0 -no-window -no-audio -no-snapshot-save
```

Use the serial from the device list below. During cold boot the state may be `offline`. Repeat until the state is `device`, the AVD name matches, boot returns 1 and the API is 37. If readiness stalls, check the emulator terminal and SDK paths.

```sh
"$adb" devices -l
serial=emulator-5554
"$adb" -s "$serial" emu avd name
"$adb" -s "$serial" shell getprop sys.boot_completed
"$adb" -s "$serial" shell getprop ro.build.version.sdk
```

Gradle connected tests can deploy to multiple devices. An ADB `-s` flag applies only to that command. If other devices are listed, stop before connected tests. Use an isolated development host with just the intended emulator or wait until it is the sole target. Leave other devices and the shared ADB server running.

## Build and test

```sh
./gradlew :app:assembleDebug :app:testDebugUnitTest
"$adb" devices -l
```

Recheck the sole target before proceeding.

```sh
./gradlew :app:connectedDebugAndroidTest
```

## Inspect a fresh launch

Instrumentation can close the activity or uninstall the app. Install the current debug APK explicitly, then launch it on the selected emulator.

```sh
pkg=com.danhaywood.timesheetapp
"$adb" -s "$serial" install -r app/build/outputs/apk/debug/app-debug.apk
"$adb" -s "$serial" shell am start -W -n "$pkg/.MainActivity"
"$adb" -s "$serial" shell dumpsys activity activities | grep 'ResumedActivity'
```

Check that MainActivity is resumed, then capture a new PNG after the first frame.

```sh
shot="$(mktemp -d)/greeting.png"
"$adb" -s "$serial" exec-out screencap -p > "$shot"
echo "$shot"
```

Open that file in an image viewer or use the agent's image inspection tool. On the reference run, “Hello Android!” appeared in full at the upper left below the status bar. Reject launcher, splash or obscured captures.

## Check results

- JVM report at `app/build/reports/tests/testDebugUnitTest/index.html`.
- Device report at `app/build/reports/androidTests/connected/debug/index.html`. Verify both `ExampleInstrumentedTest.useAppContext` and `MainActivityTest.displaysGreeting` ran and passed. The latter checks the exact displayed text using Compose semantics.
- Device XML under `app/build/outputs/androidTest-results/connected/debug/`. Inspect failures before rerunning because results can be replaced.

## Diagnose and retry

Open the failed test in the report. Compare its expected text with the screen and the semantics tree. To reproduce the diagnostic exercise, temporarily add `compose.onRoot().printToLog("TimesheetTree")` before the assertion in `MainActivityTest.kt`, importing `onRoot` and `printToLog` from `androidx.compose.ui.test`. Change only the expected text to `Hello mismatch!`. Run the connected task and expect a failure. Immediately inspect the report and recent logs.

```sh
"$adb" -s "$serial" logcat -d -t 3000 TimesheetTree:D TestRunner:I AndroidRuntime:E ActivityTaskManager:I '*:S' | grep -E 'TimesheetTree|timesheetapp|Hello mismatch' | tail -15
```

On the reference run, ActivityTaskManager showed MainActivity launching. The tree showed `Hello Android!` and TestRunner reported the mismatched expectation. The separate package check still passed. If the activity fails before printing the tree, inspect the full exception in the device report and run `"$adb" -s "$serial" logcat -b crash -d -t 100` for recent crashes. Match timestamps and package names to the current run.

Remove the temporary logging and imports, restore `Hello Android!`, rerun `./gradlew :app:connectedDebugAndroidTest` and verify both tests pass again. Update the assertion and screenshot expectation together when the timeline replaces the greeting.

On API 37, Espresso 3.5.1 failed before the assertion with `NoSuchMethodException: android.hardware.input.InputManager.getInstance`. [Espresso 3.7.0](https://developer.android.com/jetpack/androidx/releases/test#espresso-3.7.0) fixed this here. If Gradle reuses the old configuration after a dependency edit, retry once with `./gradlew --no-configuration-cache :app:connectedDebugAndroidTest`, then verify the ordinary command.

## Optional tools checked on 19 December 2026

| Integration | Result for this session | Possible use if available |
| --- | --- | --- |
| Android Studio 2026.2.3 with Air | `air-ide tool list` exposed Air views and apps only. The terminal ran the checks. Direct IDE device inspection was unavailable. | Compare the running activity and Logcat with the terminal results. |
| [Android CLI plugin](https://developer.android.com/tools/agents/android-cli/agent-plugins) | No Android CLI skill was exposed. `android layout` returned command not found. | Check the layout JSON for the greeting and inspect an annotated capture. |
| [Journeys](https://developer.android.com/studio/gemini/journeys) | No Journey runner was exposed in Air or via the terminal. No Journey was executed. | Ask the agent to launch the app and verify that the greeting is readable below the status bar. |

The optional paths remain unverified. The Gradle and ADB procedure works independently of these integrations.
