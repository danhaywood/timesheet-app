# Activity 11 manual checks

## Setup

On the Android 17 Pixel 6 Pro, use a free morning on a test date at 100% zoom for MT-1 through MT-4.
Use the normal app with the starter projects and wait for each save.
Use Undo to remove any test entries before leaving the date.
For isolated trials, open `android/` in Android Studio and use the [Android guide](../../../../docs/android-agent-workflow.md) to launch the thirteen-project client sample on the API 37 emulator.
In that sample use 07:00 for MT-2 through MT-4 because the 09:00 meeting is already booked.
Use a fresh disposable emulator database for MT-5 and MT-6.
Manual expectations are *unverified* unless recorded below.

## MT-1 Tap again to cancel

Covers pending range assignment and compressed choices.

**Given** an empty 07:00–08:00 interval.

**When** you tap 07:00 twice and then tap TDA1.

**Then** the highlight and assignment prompt disappear on the second tap and the project tap books nothing.
Select 07:00 then 07:45 then 07:30 and check that the selection shortens to 45 minutes.
Tap 07:30 again to cancel.
At 25% zoom, choose the same free slot twice from the time chooser and check that the selection clears.
Cancel and Back still work and history is unchanged.

Result:

## MT-2 Scroll and drag from the right

Covers project identification, scrolling, zoom and assignment.

**Given** the full starter catalogue in portrait and a free 09:00 slot.

**When** you scroll the palette to Domestic and drag it left onto 09:00.

**Then** the palette scrolls separately and the drop creates one 09:00–09:15 Domestic entry.
Check the coloured cells and press outline in light and dark themes.
Check that no bottom palette or position switch appears at 25% or 150%.

Result:

## MT-3 Change project without losing notes

Covers the drop-down, draft preservation and combined save.

**Given** a TDA1 entry at 09:00–09:15 with free time until 10:00.

**When** you extend the end to 10:00, type Review, open the project field and press Back.

**Then** the editor stays open with the note and new time.
Open the list again and check that all eight ECP names fit on one line at default Pixel settings.
Select BA-CS (incidents), rotate and save.
Check the new project, hour and note together.
Repeat at enlarged text size and check that the menu scrolls and the buttons stay reachable with the keyboard open.

Result:

## MT-4 Undo, Redo and branch

Covers the header, repeated reversal and deletion.

**Given** a new TDA1 quarter-hour at 09:00.

**When** you change its project to Causeway and note to Design in one save, delete it, then tap Undo twice.

**Then** the first Undo restores Causeway with Design and the next restores TDA1.
Redo twice to recover the edit and then the deletion.
Undo again, cancel a pending gap and check that Redo remains enabled.
Save a different note and check that Redo is disabled.
Check both icons have spoken labels and remain reachable at large text sizes.

Result:

## MT-5 Check reports and history lifetime

Covers atomic saves, report consistency, date navigation and restart.

**Given** a fresh disposable database and a TDA1 hour in the current month.

**When** you change the project to Causeway, undo, open Totals and select Current month.

**Then** DSP shows one hour under TDA1.
Close Totals, redo and reopen Current month.
HAL now shows one hour under Causeway and the overall duration stays one hour.
Change dates and return, then restart offline.
The saved hour remains and both history buttons are disabled.

Result:

## MT-6 Retire a project between Undo and Redo

Covers catalogue maintenance and inactive assignments.

**Given** a disposable TDA1 entry changed to TDA2 and then undone.

**When** you rename TDA2 to Retired, deactivate it and redo the reassignment.

**Then** the editor shows Retired as inactive, allows saving notes and offers active replacements.
The palette excludes Retired.

Result:

## MT-7 Rotate with an open draft in the client sample

Covers recreation in isolated sample mode.

**Given** the thirteen-project client sample and its TDA1 architecture meeting at 09:00.

**When** you delete the meeting, undo, reopen it, select TDA2, type Draft and rotate the device.

**Then** TDA2 and Draft remain in the open editor.
Cancel and check that the original TDA1 meeting returns.
Redo should delete the meeting again.
Restart the sample and confirm the meeting is back and the working database was never involved.

Result:

## Coverage

MT-1 and MT-2 check the palette and gestures (`398c0c4`), including existing scrolling, range adjustment and zoom.
MT-3, MT-6 and MT-7 check editor changes (`51c3c28`) and existing assignment rules.
MT-4 through MT-6 check two-way history (`f17599c`) and existing deletion, reporting and persistence behaviour.
Use WorkingTimelineTest for injected rollback, stale data and lost acknowledgements.

## Implementation verification

The debug build and all 37 local unit tests passed.
All 56 device tests passed on the API 37 emulator at the Pixel’s 1440 × 3120 resolution and 560 dpi.
The enlarged project label check also passed at system font scale 2.0.
The client sample screenshot confirmed that DP-CM-PFMAIN fits on one line in the palette.
The normal APK was installed in place and launched on the Pixel 6 Pro.
The user reported on 2026-12-20 that Activity 11 worked well on the Pixel.
Spoken TalkBack feedback was not reported.
