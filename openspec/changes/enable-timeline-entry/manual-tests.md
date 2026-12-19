# Manual testing for timeline entry

## Setup

Use the Android Studio app configuration on Medium Phone API 37 in portrait at default font size.
Alternatively use the Gradle and ADB commands in `docs/android-agent-workflow.md`.
Start each scenario independently by force-stopping and relaunching the app.
This resets Friday 18 December 2026 to eight in-memory allocations in Overview.
Do not use real work information because edits are temporary.
Use a mouse press and drag on the emulator to simulate touch.
For resize, hold the card until it highlights, release and drag a handle from its centre.
The automated counterpart is `TimelineEntryTest`.

## MT-1 — Display a scrollable sample day and preserve gaps

**Given** the fresh day in Detail with the device offline.

**When** swiping up immediately on a card, then returning to the morning.

**Then** the timeline scrolls while the six projects stay fixed.
The Alpha meeting still ends at 10:00 and the blank coffee interval precedes Admin at 10:15.
No editor opens and no times change.

Result:

## MT-2 — Create, preview, reject an overlap and resize both endpoints

**Given** the initial gap after Beta at 12:15 and Domestic at 12:30–13:00.

**When** dragging Alpha from the palette into the gap and pausing before release.

**Then** the hint shows 12:15–12:30.
Release and drag the lower handle down one interval.
Expect an overlap message and unchanged entries.
Hold Domestic, release and drag its upper handle to 12:45.
Hold the new Alpha, release and drag its lower handle to 12:45 again.
Verify Alpha at 12:15–12:45, Domestic at 12:45–13:00 and Delta starting at 13:00.

Result:

## MT-3 — Move across occupied time and cancel

**Given** Admin at 10:15–10:30 with description Email.

**When** holding Admin still until the long press registers.

**Then** Admin highlights with “↕ Move” and the header shows “Drag to move · Release to resize”.
Release without moving and verify the highlight gives way to two resize handles.
Hold the centre again and drag onto the morning meeting, then repeat with release over the palette.
The first operation reports a conflict and the second abandons the drag.
Admin remains unchanged.
Hold Admin again and move past Beta into 12:15–12:30.
Only the destination is checked for conflicts.
Verify Email moved with Admin, the old slot is empty and Beta is intact.

Result:

## MT-4 — Edit details and delete

**Given** the original Admin entry.

**When** tapping Admin, changing the description and cancelling.

**Then** Email remains.
Open it again, choose Gamma, enter Follow-up and save.
Check the new colour and description in Detail.
Tap the updated entry, request deletion and cancel to retain it.
Confirm deletion on the next attempt and verify 10:15–10:30 is empty.

Result:

## MT-5 — Keep edits during the session

**Given** a new Alpha allocation dropped into 12:15–12:30.

**When** switching to Detail, scrolling away and back to midday and returning to Overview.

**Then** Alpha appears exactly once at the chosen time.
Force-stop and relaunch to check that the original gap returns.

Result:

## MT-6 — Last slot and minimum duration

**Given** Overview scrolled to 24:00.

**When** dragging Gamma diagonally into the last blank quarter-hour.

**Then** Gamma occupies 23:45–24:00.
Drag its end handle back to 23:45.
Expect the minimum duration warning and unchanged times.

Result:

## MT-7 — Work outside core hours

**Given** a fresh Overview opening at 06:00.

**When** switching to Detail, scrolling back to 05:00, dropping Alpha into the first slot and dragging its lower handle down four slots.

**Then** Alpha spans 05:00–06:15 across the change in shading at 06:00.
Switch to Overview and check the allocation is unchanged.
Scroll to the evening and check that shading resumes at 19:00 and continues to 24:00.

Result:

## Coverage

MT-1 checks the existing scrolling and initial layout.
MT-2 through MT-7 exercise the editing changes and the seven added requirements.
The Android Studio launch path and physical-device ergonomics are *unverified*.
