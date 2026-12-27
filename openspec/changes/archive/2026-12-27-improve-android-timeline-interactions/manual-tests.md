# Android timeline checks

## Setup
Open `android/` in Android Studio and run the debug app on an API 37 emulator.
Use a disposable working profile with setup completed and at least one active project.
For the isolated sample run `adb -s emulator-5554 shell am start -S -W -n com.danhaywood.timesheetapp/.MainActivity --ez sample true` on the selected emulator.

## MT-1 Navigate working days offline
**Given** Local is open on 27 December 2026 at normal font size, with the palette scrolled if possible.
**When** page forward, then back several times.
**Then** Sun 27 and Mon 28 alternate, the full date remains accessible and the palette stays in position without blank frames.
Repeat with font scale 1.35 and check that tiles stay at the same height.
Check that the picker still opens and bookings belong to the selected day.

Result:

## MT-2 Compare timeline scales
**Given** the working timeline is open.
**When** set 125%, force stop and reopen normally.
**Then** the scale reads 125% in Local and Server, while a fresh sample starts at 100%.
Reset working zoom and repeat the restart to verify 100%.

Result:

## MT-3 Resize either endpoint and scroll during time edits
**Given** a free working day with one allocation from 07:00 to 07:30 at 100%.
**When** hold and release the allocation, then drag its end near the bottom inside the grid and hold still for two seconds.
**Then** later times appear continuously and the preview extends in quarter hours.
Release inside the grid and check that scrolling stops and handles disappear.
Check that one Undo restores 07:00–07:30.

Result:

## MT-4 Scroll during time edits and cancel
**Given** a fresh sample showing the 09:00 architecture meeting at 100%.
**When** hold the meeting, drag it just inside the top edge, wait and touch with a second finger.
**Then** earlier times appear until 05:00 at most, cancellation stops scrolling and the meeting remains at 09:00–10:00.
This also checks existing pinch cancellation.

Result:
