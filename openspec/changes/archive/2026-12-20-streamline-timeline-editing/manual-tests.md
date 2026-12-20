# Activity 4 phone and emulator checks

## Setup

Run the app configuration from `android/` on an API 37 Medium Phone emulator or the Pixel 6 Pro running Android 17.
The [emulator guide](../../../../docs/android-agent-workflow.md) includes terminal launch and screenshot commands.
Begin each check with a fresh process and the Friday 18 December 2026 sample.
Use minus to reach 50% unless a check specifies another zoom.
Use the palette arrow to move the projects between the right and bottom.
Changes last only for this session.
These checks cover the range, boundary, undo and palette UI change.
The user reported that Activity 4 worked nicely on the Pixel 6 Pro on 20 December 2026.
The individual comparisons below have no recorded timings, mis-tap counts or preferred layout.

## MT-1 — Assign a selected range

**Given** the unallocated morning before Gamma, tap 07:45 and then 07:00.
**When** the readout shows 07:00–08:00 for 60 minutes, zoom in and tap Beta.
**Then** one hour of Beta appears, the selection clears and another project tap alone changes nothing.
Undo restores the empty hour.
Try selecting 10:00 and then 12:15 across Admin and Beta.
Expect a conflict and the original 15-minute selection.
Cancel clears it.
Repeat with Back (unverified).

Result:

## MT-2 — Fill a bounded gap deliberately

**Given** the original Beta development card, hold and release it and drag its lower-right handle up to 11:00.
**When** you tap 11:30 and choose Fill gap, inspect the preview before tapping Gamma.
**Then** the highlighted interval spans 11:00–12:30 and becomes one Gamma entry after the tap.
The 10:00 break is unchanged.
Undo restores the empty 90 minutes.
A tap at 07:00 offers no Fill gap.

Result:

## MT-3 — Adjust a shared boundary and preview and validate time edits

**Given** Admin ending at 10:30 and Beta beginning at 10:30, hold and release Beta.
**When** you drag the central Both handle to 10:45, pause and inspect the two proposed intervals.
**Then** release extends Admin and shortens Beta by one quarter-hour.
Undo restores both.
Try dragging the boundary to 10:15 instead.
Expect a minimum duration error and no edit (unverified by hand).
Repeat with a second finger before release and expect cancellation.
The 09:00 meeting has no shared control at its 10:00 end.

Result:

## MT-4 — Identify projects and allocations in both layouts

**Given** the morning at 100%, check the 09:00 meeting and switch to the bottom palette.
**When** you scroll to midnight, find Gamma and drag upwards to 23:45.
**Then** Gamma ends at midnight and its colour matches the palette.
Switch back and undo.
The position and zoom stay unchanged by undo.
Verify horizontal palette scrolling alone creates nothing and pinch around a visible hour in each layout.

Result:

## MT-5 — Undo the last committed edit

**Given** a fresh morning, delete Admin with confirmation.
**When** you drop Alpha on the occupied 09:00 meeting, dismiss the error and press Undo.
**Then** Admin returns at 10:15 with description Email and Undo becomes unavailable.
Create a new entry at 12:15, change its description and undo.
The new entry remains with its original empty description.
This combined phone sequence is unverified.

Result:

## MT-6 — Compare one-handed entry and whole-edit undo

**Given** a fresh session for each row below, set the indicated palette, choose 50% and bring 10:00–12:30 into view.
Tap the 10:30–12:15 Beta entry and confirm deletion.
**When** ready, time reconstruction of Alpha 10:30–11:00 followed by Beta 11:00–12:15.
For dragging, drop each project into its start slot and extend its end handle.
For tapping, tap 10:30, 10:45 and Alpha, then 11:00, 12:00 and Beta.
Hold and release Alpha, move Both from 11:00 to 11:15, undo once and stop timing.
**Then** Alpha and Beta meet at 11:00 again and both the 10:00 and 12:15 breaks remain empty.
Record any mis-taps, accidental edits and the combination you prefer.

| Palette | Method | Seconds | Mis-taps | Accidental edits or notes |
| --- | --- | --- | --- | --- |
| Right | Drag | | | |
| Right | Tap | | | |
| Bottom | Drag | | | |
| Bottom | Tap | | | |

Result:

## Emulator verification

On 20 December 2026 the API 37 Medium Phone passed all 19 connected tests.
The 13 JVM tests also passed.
At 50% both layouts showed the 09:00 meeting, empty 10:00 slot, Admin and Beta in sequence.
All six names were readable on the bottom strip at 1080 × 2400 and 420 dpi.
The right-hand drag preview showed Alpha at 12:15–12:30 and the bottom layout showed the selected 10:00–10:15 interval with Fill gap and Cancel.
The palette return gesture leaves the selection intact after exceeding touch slop.
