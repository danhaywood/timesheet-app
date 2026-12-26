# Check the Android app from a terminal

In Android Studio, open the `android/` directory containing `settings.gradle.kts`, wait for Gradle sync and select the app run configuration.
Reopen that directory even if the old root still contains local IDE settings.

Start at the worktree root in zsh or bash.

```sh
cd android
```

Run the remaining blocks in order from this directory.
All APK, source and report paths below are relative to it.
Stop at a failed check.
Keep logs and screenshots outside the repository.

## Locate the tools

The Gradle daemon criteria request JDK 25.
Use a local JDK 25 installation (on macOS try `/usr/libexec/java_home -V` or check SDKMAN).
The example uses the reference machine's SDKMAN version.
Use the SDK path shown in SDK Manager to set `ANDROID_HOME` in a fresh checkout.
Alternatively let Android Studio create the ignored `android/local.properties` with `sdk.dir` for this checkout.
An old `local.properties` at the repository root is outside the Android build.
Install platform 37, platform-tools, the emulator and an API 37 system image through SDK Manager if missing.

```sh
export JAVA_HOME="$HOME/.sdkman/candidates/java/25.0.4-tem"
if [ -z "${ANDROID_HOME:-}" ] && [ -f local.properties ]; then
    export ANDROID_HOME="$(sed -n 's/^sdk.dir=//p' local.properties)"
fi
: "${ANDROID_HOME:?Set ANDROID_HOME to the SDK directory from SDK Manager}"
adb="$ANDROID_HOME/platform-tools/adb"
emulator="$ANDROID_HOME/emulator/emulator"
"$JAVA_HOME/bin/java" -version
./gradlew --version
"$emulator" -list-avds
"$adb" devices -l
```

## Select one emulator

Use Device Manager to create a Medium Phone API 37 AVD if needed.
Reuse it if already running.
Otherwise, run this in another terminal with the same SDK variables and keep it open.

```sh
"$emulator" -avd Medium_Phone_API_37.0 -no-window -no-audio -no-snapshot-save
```

Use the serial from the device list below.
During cold boot the state may be `offline`.
Repeat until the state is `device`, the AVD name matches, boot returns 1 and the API is 37.
If readiness stalls, check the emulator terminal and SDK paths.

```sh
"$adb" devices -l
serial=emulator-5554
"$adb" -s "$serial" emu avd name
"$adb" -s "$serial" shell getprop sys.boot_completed
"$adb" -s "$serial" shell getprop ro.build.version.sdk
```

Gradle connected tests can deploy to multiple devices.
An ADB `-s` flag applies only to that command.
If other devices are listed, skip the Gradle connected task.
Use the targeted instrumentation commands below while the emulator shares the host.
Leave other devices and the shared ADB server running.

## Build and test

```sh
./gradlew :app:assembleDebug :app:testDebugUnitTest
"$adb" devices -l
```

Recheck the sole target before proceeding.

```sh
./gradlew :app:connectedDebugAndroidTest
```

If the Pixel is connected too, skip the Gradle connected task and explicitly target only the verified emulator instead.

```sh
./gradlew :app:assembleDebugAndroidTest
"$adb" -s "$serial" install -r app/build/outputs/apk/debug/app-debug.apk
"$adb" -s "$serial" install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
"$adb" -s "$serial" shell am instrument -w com.danhaywood.timesheetapp.test/androidx.test.runner.AndroidJUnitRunner
```

Check the runner output for failures and the final test count.
This route produces no Gradle connected report.

## Inspect a fresh debug sample launch

Instrumentation can close the activity or uninstall the app.
Install the current debug APK explicitly, then launch it on the selected emulator.

```sh
pkg=com.danhaywood.timesheetapp
"$adb" -s "$serial" install -r app/build/outputs/apk/debug/app-debug.apk
"$adb" -s "$serial" shell am start -S -W -n "$pkg/.MainActivity" --ez sample true
"$adb" -s "$serial" shell dumpsys activity activities | grep 'ResumedActivity'
```

Check that MainActivity is resumed and wait for the first frame.
Start with a fresh launch at 06:00 and 100%.
Tap minus twice to reach 50%.
For a headless emulator measure button centres on the launch screenshot and use the coordinates with ADB.
The commands below assume a 1080 × 2400 Medium Phone at 420 dpi with default text size and insets.

```sh
shots="$(mktemp -d)"
"$adb" -s "$serial" exec-out screencap -p > "$shots/launch.png"
for tap in 1 2; do "$adb" -s "$serial" shell input tap 110 400; sleep 1; done
sleep 1
"$adb" -s "$serial" exec-out screencap -p > "$shots/50.png"
```

Tap plus four times to reach 150% and bring 10:00 near the centre.

```sh
for tap in 1 2 3 4; do "$adb" -s "$serial" shell input tap 970 400; sleep 1; done
sleep 1
"$adb" -s "$serial" shell input swipe 460 1750 460 1110 1200
sleep 1
"$adb" -s "$serial" exec-out screencap -p > "$shots/150.png"
```

Inspect both PNGs independently of the test results.
Find the Alpha architecture meeting at 09:00, the empty quarter-hour at 10:00, Admin at 10:15 and Beta immediately afterwards.
Check the fixed palette and confirm the shortest entry is legible.
Reject launcher, splash or obscured captures.

## Verify first launch on a disposable store

A new working installation needs one verified connection and explicit confirmation before real capture.
The Android tests launch MainActivity with a unique Room file, private test settings and synthetic MyWeek and MyCatalogue replies based on `contract/graphql/samples/mobile.response.json`.
The first read verifies the owner and policy and the second supplies the reviewed catalogue and its identity.
These checks use no private credentials or live service.
Install both debug APKs with the targeted commands above and run the following from `android/`.

```sh
pkg=com.danhaywood.timesheetapp
"$adb" -s "$serial" shell am instrument -w -e class "$pkg.FirstLaunchTest" \
    "$pkg.test/androidx.test.runner.AndroidJUnitRunner"
```

For an interactive check, run this single method instead and keep the emulator visible.

```sh
"$adb" -s "$serial" shell am instrument -w -e walkthrough true \
    -e class "$pkg.FirstLaunchTest#confirmAndCheckOfflineRelaunch" \
    "$pkg.test/androidx.test.runner.AndroidJUnitRunner"
```

The test enters the synthetic Serve address and waits up to four minutes.
Use **Check connection** and review Dan, start and end times, 15 minutes, four clients, five projects and four tickets.
Rotate the screen and check the same review is retained.
Use **Get started** to open today's empty Local timeline.
Tap a free time and assign TDA1 from the palette.
The test immediately relaunches the activity against the same database with an unavailable transport and verifies the booking survived without another request.
It leaves the reopened timeline visible for ten seconds before removing the fixture.
Repeat with enlarged text and TalkBack and restore the emulator settings afterwards.
Use **Try sample data** to demonstrate offline editing before setup without creating real bookings.

## Verify catalogue association on upgrade

Use the same targeted instrumentation command with `$pkg.AssociationUiTest` for the upgrade review and `$pkg.AssociationStorageTest` for migration and recovery.
An installed version 15 store opens offline without an automatic request.
Choose **Local → More options → Sync** to compare the complete snapshot with the last agreed values.
Check the server address, owner, dataset, matching records and exceptions before confirming.
The BA-M-ESTUIX fixture requires explicit acknowledgement and retains that project locally after restart.
Cancellation leaves the original baseline available and a new sync requires a new review.
Association requires no catalogue write permission and never uploads.
A subsequent sync can publish pending catalogue edits when the owner has the Wicket write grant.
Keep the original store intact if the server rejects MyCatalogue or the dataset or restore identity changes.

## Verify manual catalogue sync

Run SyncJournalTest, SyncStorageTest, CatalogueSyncTest, CatalogueRefreshTest and AssociationUiTest against the selected emulator.
The disposable transport checks receipts, permission loss, stale replies and recovery without a live grant.
For an enlarged text check, record the original emulator font scale, set it to 1.35 and restore it after testing.

For live verification upgrade in place and check the saved owner and pending work first.
Start with a read-only binding and verify the catalogue-only summary and any missing references under **Details**.
A missing BA-M-ESTUIX stays local without adding a pending edit.
The Server toolbar still refreshes only the selected week.
With explicit approval for all pending catalogue edits and a Wicket catalogue write grant, create a dedicated unused project on Android.
Choose **Local → More options → Sync**, verify the project on the web, correct its description there and sync again.
Check the resulting project, pending count and a repeat with no additional changes.
Open the Local save status to inspect correction history offline after a competing edit.
Keep pending bookings for the activity release and restore the agreed grant after the test.

## Check normal offline work on an isolated emulator

The debug sample above never opens the working database.
For an independent example day with all thirteen starter projects, launch the debug app with both flags.
Edits last only for that sample session and do not contribute to reports.

```sh
"$adb" -s "$serial" shell am start -S -W -n "$pkg/.MainActivity" --ez sample true --ez clients true
```

Finish the example with Back and launch normally to return to saved work.
Omit both flags for normal use.
For the persistent offline checks below use an already configured disposable installation containing TDA1 and TDA2.
Fresh installs show setup and import the actual authorised catalogue only after **Get started**.
An existing pre-setup store opens offline with its original data and shows the absence of a shared baseline in Connection.
Normal launches after setup open Local today even when disconnected.
The isolated instrumentation fixture above leaves the normal installation untouched.
Work is local to this installation and excluded from cloud backup and device transfer.
Uninstalling, clearing storage or letting Gradle remove the app can erase it.
Use only disposable test data on the emulator and upgrade personal devices in place.

```sh
"$adb" -s "$serial" shell cmd connectivity airplane-mode
"$adb" -s "$serial" shell cmd connectivity airplane-mode enable
"$adb" -s "$serial" shell am start -S -W -n "$pkg/.MainActivity"
```

1. Note the original airplane mode and verify the full local date and device-only status.
   Use Previous to find a free time yesterday, for example 07:00.
   Tap the slot and TDA1, then long-press the entry and drag its end to 07:30.
   Tap the entry and save the description Review.
2. Wait for the saved status, use Next and repeat the force-stop and launch command above.
   Today should open without yesterday’s entry.
   Create TDA2 at the same time and wait for save.
3. Force-stop and relaunch again.
   Verify TDA2 today and use Previous to confirm TDA1, Review and both times yesterday with Undo disabled.
   Use Today, tap the date, select yesterday in the picker and verify the same TDA1 again.
4. Tap Delete once on TDA1 and wait for save.
   Force-stop and relaunch, check TDA2 and use Previous to verify the deletion persisted.
   Remove the test TDA2 and repeat the restart.
   Restore the original airplane setting with `cmd connectivity airplane-mode disable` if it was off.

Pair this check with TimesheetDatabaseTest for UUID continuity and rollback between the two writes of a handover.
Launch the debug sample again before continuing with sample gestures.

## Check results

- JVM report at `app/build/reports/tests/testDebugUnitTest/index.html`.
- Device report at `app/build/reports/androidTests/connected/debug/index.html`.
  Check `ExampleInstrumentedTest.useAppContext`, `MainActivityTest.displaysSampleDay` and all `DailyTimelineTest` cases.
  The activity assertion identifies the date and meeting independently of the palette.
- Device XML under `app/build/outputs/androidTest-results/connected/debug/`.
  Inspect failures before rerunning because results can be replaced.

## Diagnose and retry

Open the failed test in the report and compare the expected content with the screenshot and semantics tree.
Temporarily add `compose.onRoot().printToLog("TimesheetTree")` before the meeting assertion in `MainActivityTest.kt`, importing `onRoot` and `printToLog` from `androidx.compose.ui.test`.
Change only the expected description from `Architecture meeting` to `Wrong meeting`.
Run the connected task and expect a failure.
Immediately inspect the report and recent logs.

```sh
"$adb" -s "$serial" logcat -d -t 4000 TimesheetTree:D TestRunner:I '*:S' | grep -E 'Architecture meeting|Wrong meeting|Email'
```

On the reference run, the tree contained `Alpha, 09:00–10:00, Architecture meeting` while TestRunner reported the mismatched description.
If launch fails before the tree prints, inspect the report and run `"$adb" -s "$serial" logcat -b crash -d -t 100`.
Match timestamps and package names to the current run.
Remove the temporary logging and imports, restore the meeting description and rerun `./gradlew :app:connectedDebugAndroidTest`.

On API 37, Espresso 3.5.1 failed before the assertion with `NoSuchMethodException: android.hardware.input.InputManager.getInstance`.
[Espresso 3.7.0](https://developer.android.com/jetpack/androidx/releases/test#espresso-3.7.0) fixed this here.
If Gradle reuses the old configuration after a dependency edit, retry once with `./gradlew --no-configuration-cache :app:connectedDebugAndroidTest`, then verify the ordinary command.

## Optional tools checked on 19 December 2026

| Integration | Result for this session | Possible use if available |
| --- | --- | --- |
| Android Studio 2026.2.3 with Air | `air-ide tool list` exposed Air views and apps without direct IDE device inspection. | Compare the running activity and Logcat with the terminal results. |
| [Android CLI plugin](https://developer.android.com/tools/agents/android-cli/agent-plugins) | No Android CLI skill was exposed. `android layout` returned command not found. | Check the layout JSON for the morning meeting and inspect an annotated capture. |
| [Journeys](https://developer.android.com/studio/gemini/journeys) | No Journey runner was available in Air or via the terminal, so this path remains unverified. | Ask the agent to launch the app and verify that the sample date is readable below the status bar. |

The optional paths remain unverified.
The Gradle and ADB procedure works independently of these integrations.

## Zoom observations on 20 December 2026

On the reference emulator the 50% screenshot covered approximately 05:00–13:40 and the 150% screenshot covered 08:27–11:25.
Both showed the blank 10:00 quarter-hour, Admin and the adjoining Beta card with all six palette labels in the same positions.
Admin showed the project and times at 50% and also showed Email at 150%.
Visible hours vary with display and font settings.

## Historical observations before zoom on 19 December 2026

The Medium Phone API 37 emulator ran offline at 1080 × 2400 pixels, 420 dpi and default font size.
Before the day was extended to 05:00–24:00, the two captures showed these ranges.
The Admin heights come from the accessibility bounds for the Email entry in `"$adb" -s "$serial" exec-out uiautomator dump /dev/tty`.

| Scale | Approximate visible range | Admin height | Short entry |
| --- | --- | --- | --- |
| Overview | 08:00–16:38 | 52 px (20 dp nominal) | Project and times |
| Detail | 08:00–11:36 | 126 px (48 dp) | Project, times and Email |

In both themes the blank coffee interval was distinct from Admin, the six palette names were legible and the morning labels fit without clipping.
In dark mode the card fills were subtle, with names and coloured edges providing the clearest distinction.
Scrolling to the bottom exposed the 17:45 end of Alpha and the 18:00 label.
This comparison establishes available space only.
Gesture accuracy, larger font sizes and physical devices still need testing.

## Check direct timeline editing

Run `./gradlew :app:connectedDebugAndroidTest` and check all `TimelineEntryTest` and `RetrospectiveUiTest` cases in the device report.
They inject touch events using measured bounds and verify committed entries as well as visible labels.
If a new test is missing from a cached run, repeat with `--no-watch-fs --no-configuration-cache` and check the XML for its name.

Start a fresh sample session using the launch commands above.
Tap minus twice to use 50% for the following sequence.

1. Drag Alpha from the right-hand palette into the blank quarter-hour above Domestic.
   Pause before release and inspect the 12:15–12:30 preview in the header.
2. Release and drag the lower-right handle to 12:45.
   Expect “Overlaps Domestic” and no change.
3. Hold the centre of Domestic, release and drag its upper-left handle down one slot to 12:45.
4. Hold the new Alpha entry and release, then drag its lower-right handle to 12:45.
   Tap the time gutter to clear the handles.
5. Capture a 50% PNG, tap plus twice, scroll to midday and capture another PNG.
   Verify Alpha at 12:15–12:45 and Domestic at 12:45–13:00 in both.
6. Force-stop and relaunch to verify the original gap returns.

For a headless preview on the reference emulator (1080 × 2400, default text size, 50% after a fresh launch), the following coordinates worked.
Check a fresh screenshot first and adjust for device size and insets.

```sh
"$adb" -s "$serial" shell input motionevent DOWN 942 760
"$adb" -s "$serial" shell input motionevent MOVE 760 800
"$adb" -s "$serial" shell input motionevent MOVE 420 2197
"$adb" -s "$serial" exec-out screencap -p > "$shots/preview.png"
"$adb" -s "$serial" shell input motionevent UP 420 2197
```

A quick vertical swipe over a card scrolls.
Hold until the card highlights and the header shows “Drag to move · Release to resize”.
Drag without lifting to move the card, or release to reveal its resize handles.
Tap a card to adjust either endpoint by slider or by 15-minute buttons, change project and notes, or delete in one tap.
Open Project, check the selected mark and press Back to close the list without discarding the draft.
Check each ECP name in the list and in the collapsed field on the client sample.
At 25% and 50% with standard text, use the time chooser to distinguish adjacent entries and empty quarter-hours.
On a disposable working day, create a quarter-hour, extend it, add a note and delete it.
Undo four times, waiting for each save, and confirm the day stays empty after restart.
Check the working day pager and zoom slider share a row in standard portrait and remain usable with enlarged text.
Verify the full date, both endpoint controls and the deletion announcement with TalkBack.
The viewport stays still during editing, so bring the destination into view first.
At 50%, handles can cover part of a short entry.
Use the centre for taps and holds, or zoom in for larger targets.
On API 37 a steep drag into 23:45–24:00 succeeded and a resize to zero duration showed “Minimum 15 minutes”.

## Check retrospective corrections

Start a fresh day at 50% and inspect the right-hand palette.
Tap 07:00, then 07:45 and verify that the highlighted interval ends at 08:00.
Tap Alpha to assign the hour and Undo to clear it.
Select the 10:00 break and check that Fill gap previews the gap without booking it.
Cancel and confirm that the break remains empty.

Hold Beta at 11:00 and release.
The centre control labelled Both at 10:30 moves the handover with Admin.
Drag it to 10:45, check both preview intervals and release.
Undo must restore both original entries together.
Use the outer handles for changing only Beta.

Scroll the right-hand palette independently and drag a project left onto a free slot.
Check the project-colour fill and press outline in both themes.
Select a free slot twice and verify that it clears without changing Undo or Redo.
For a longer interval tap the last chosen endpoint again to cancel, or tap inside to shorten.
At compressed zoom choose the same slot in the chooser each time.
Undo and Redo the assignment with the header icons, then Undo and commit a different assignment to clear Redo.
