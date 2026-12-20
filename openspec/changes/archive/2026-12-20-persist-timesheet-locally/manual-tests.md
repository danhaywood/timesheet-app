# Manual tests for offline days

## Setup

Open `android/` in Android Studio with an isolated Medium Phone API 37 emulator.
Use the [emulator guide](../../../../docs/android-agent-workflow.md) to build, install and target the debug APK and to set the shell variables below.
Use an empty test installation or choose unused slots.
All examples create their own records in the emulator’s private `timesheet.db`.
Keep personal phones out of instrumentation runs.

Launch normally in airplane mode with the following command, repeating it to force-stop and restart without clearing storage.

```sh
"$adb" -s "$serial" shell am start -S -W -n "$pkg/.MainActivity"
```

Append `--ez sample true` for the isolated sample.
Restore the emulator’s original airplane setting afterwards.
The running app was checked on 20 December 2026.
Expectations checked only through automated tests or inspection are marked *unverified manually*.

## MT-1 — Initialise local records and navigate offline

**Given** a fresh installation with 07:00 free today and yesterday, open normally.
**When** you use Previous, tap 07:00, assign Alpha, long-press the entry and drag its end to 07:30, enter Review in the editor and save.
Use Next and assign Beta at 07:00 today.
Wait for the device-only saved status and restart.
**Then** today has only Beta at 07:00 and Previous shows Alpha with Review at 07:00–07:30 and no Undo.
Use Today and select yesterday through the date picker to see the same Alpha.
Both days offer Alpha, Beta, Gamma, Delta, Admin and Domestic in that order.

Result:

## MT-2 — Save deletion and Undo atomically

**Given** an empty today, create Alpha from 09:00 to 10:00 and Beta from 10:00 to 11:00 using the first and last quarter-hour of each range.
**When** you hold Beta, drag Both to 10:15 and use Undo, restart after saving.
**Then** both entries meet at 10:00 and Undo is disabled.
Delete and confirm both entries and restart again.
The day stays empty with all six projects.
The paired Undo restart is *unverified manually*.

Result:

## MT-3 — Verify the sample screen and existing gestures

**Given** a debug sample launch, check Friday 18 December 2026 and the temporary status.
**When** you inspect the morning at 50% and 150% as in the guide, locate the 09:00 Alpha architecture meeting, 10:00 gap, 10:15 Admin entry and Beta at 10:30.
**Then** all are distinguishable with the right palette.
Move the palette below the grid, add an entry in the gap and restart the sample.
The original gap returns and the normal launch retains its own records.
The sample edit and restart are *unverified manually*.

Result:

## MT-4 — Preserve session state and calendar dates

**Given** a working day with a new entry, switch to the bottom palette at 150% and scroll to 24:00.
**When** you cancel the date picker, check Undo, then use Next.
**Then** the bottom palette, zoom and final slot stay visible and Undo clears.
Pick 29 February 2028, record Gamma at 23:45 and change the emulator time zone.
The same date still shows Gamma ending at 24:00 and Today opens the new local date.
Restore the original zone.
This scenario is *unverified manually*.

Result:

## MT-5 — Communicate storage outcomes and protect drafts

**Given** the debug instrumentation suite on the isolated emulator, run WorkingTimelineUiTest and TimesheetDatabaseTest using the guide.
**When** the tests pause a save, fail a read with notes open and reject the second write of a handover, inspect the runner results.
**Then** navigation stays unavailable during save and failed edit recovery, retry saves once, the open draft survives and the database reopens with the original handover.
These injected failures are *unverified manually*.

Result:

## MT-6 — Limit storage to the installation

**Given** a debug APK, inspect both backup resources with the SDK build tools.

```sh
for rule in backup_rules data_extraction_rules; do
    "$ANDROID_HOME/build-tools/36.0.0/aapt2" dump xmltree app/build/outputs/apk/debug/app-debug.apk --file "res/xml/$rule.xml"
done
```

**When** you compare the rules with the saved status on a normal launch, check the legacy, cloud backup and device transfer sections.
**Then** each excludes the database domain at path `.` and the screen says work is saved on this device only.
Actual transfer between devices is *unverified manually*.

Result:

## Pixel trial

On 20 December 2026 the user reported that Activity 6 worked well on the Pixel 6 Pro.
The [timeline ergonomics proposal](../../../planned-changes/improve-timeline-ergonomics/proposal.md) records the follow-up ideas for a shared navigation and zoom row and a 25%–150% zoom range.
