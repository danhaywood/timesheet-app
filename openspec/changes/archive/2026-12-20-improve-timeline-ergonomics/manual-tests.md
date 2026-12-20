# Activity 9 manual checks

## Setup

Open `android/` in Android Studio and use a disposable Medium Phone API 37 emulator for saved edits.
Use the Android 17 Pixel 6 Pro in portrait for the equivalent touch trial.
Start with default text and display sizes unless specified.
Use the [Android guide](../../../../docs/android-agent-workflow.md) for the two isolated sample launches, emulator selection and normal offline launch.
The original sample contains Alpha and Admin and the client example has thirteen starter projects.
Sample changes disappear on relaunch.
Use a fresh, empty working date in the current month for normal-mode scenarios.
Use a disposable database for restart and report comparisons.
Do not clear the phone’s data.
Manual expectations are unverified unless recorded below.

## MT-1 Walk back an entire sequence

Covers multi-step Undo, session lifetime and atomic storage.

**Given** an empty working day with the starter catalogue.

**When** you create TDA1 at 09:00–09:15, extend to 10:00, save the note Review, delete once and tap Undo four times, waiting for each save.

**Then** the four states are an annotated hour, a plain hour, a plain quarter-hour and an empty day.
Undo is disabled and the day remains empty after process restart.

Result:

## MT-2 Edit multiple fields

Covers endpoint bounds, editor save, project selection and report refresh.

**Given** TDA1 from 10:00 to 11:00 between entries ending at 09:30 and starting at 12:00.

**When** you open TDA1, move the start to 09:45 and end to 11:30, select Causeway, add Review, rotate and save.
Open Totals for the current month, close it and undo.

**Then** the limits stay at 09:30 and 12:00 and the draft survives rotation.
HAL gains 1h 45m and DSP loses 1h before Undo.
One Undo restores the entire original entry and both neighbours remain untouched.

Result:

## MT-3 Cancel and delete

Covers immediate deletion, cancellation and successful recovery.

**Given** Admin at 10:15–10:30 with Email on the original sample day.

**When** you change the description and cancel, then open it again, change project without saving and tap Delete once.

**Then** cancellation preserves Email, deletion immediately frees the slot and Undo restores Admin with Email.
Check the app announces deletion and offers Undo without a confirmation dialog.

Result:

## MT-4 Check time limits and accessibility

Covers the range slider, missing neighbours, fixed intervals and keyboard access.

**Given** an isolated working entry at 10:00–11:00 with large text and TalkBack enabled.

**When** you inspect the range, move either endpoint by button, enter a note with the keyboard and cancel.
Repeat with a previous entry ending at 09:30, then add a next entry at 12:00 and remove the previous one.

**Then** the three ranges are 08:00–13:00, 09:30–13:00 and 08:00–12:00.
Buttons announce the affected endpoint and only move it by 15 minutes.
Save and Cancel remain reachable.
For a 15-minute entry between touching neighbours the times are fixed and notes and project remain editable.

Result:

## MT-5 Read ECP names

Covers the widened editor.

**Given** the client sample at standard portrait size.

**When** you tap the 09:00 TDA1 meeting and select each of the eight ECP projects in turn.

**Then** each name fits on one line before and after selection, including BA-CS (incidents).
At larger text sizes the chips can occupy their own rows and all names remain readable.

Result:

## MT-6 Compact navigation and scale

Covers day navigation, zoom, accessible layout and session scope.

**Given** a normal working day in portrait at default text size with a saved edit available to undo.

**When** you use the slider, buttons and pinch, try to go beyond both extremes and page to tomorrow at 25%.
Open the date picker, cancel it, return to Today and reset using the percentage.

**Then** the pager, date and zoom controls share a row, the slider follows each interaction and buttons step through 25%, 50%, 75%, 100%, 125% and 150%.
The date button announces the full date.
Changing day preserves scale and clears history.
Reset returns to 100%.
With enlarged text, verify wrapping leaves each control reachable.

Result:

## MT-7 Choose compressed entries

Covers short labels, gaps, touch and gesture regression.

**Given** the original sample at 25% with the morning visible.

**When** you tap Admin at 10:15, choose it, cancel the editor and repeat to choose the adjacent free 10:00 slot.
Try scrolling across the same area, switch palette positions and zoom back to 100%.
Hold an entry to expose its handles and try moving it near each viewport edge.

**Then** the chooser distinguishes free time, Admin and Beta in chronological order.
The selected quarter-hour remains highlighted on zoom.
Scrolling alone makes no edits and the handles and palette work independently.
Check that the tick marks align with entries and note any difficulty reaching an edge.

Result:

## MT-8 Retain history across maintenance

Covers catalogue refresh, inactive assignments, interrupted writes and Undo lifetime.

**Given** a disposable working day with a saved TDA1 activity.

**When** you add a note, reassign to TDA2, rename TDA1 to Atlas and retire it.
Recreate the activity, switch palettes, then undo twice.

**Then** the first Undo restores inactive Atlas and the second restores its previous note.
Project maintenance remains in force and changing day clears the stack.
Use WorkingTimelineTest for deterministic failed writes, lost acknowledgements and stale data checks.

Result:

## Coverage

MT-1 and MT-8 cover the history change.
MT-2 through MT-5 cover editor and deletion changes.
MT-6 and MT-7 cover navigation, zoom, selection and gesture interactions.
MT-1, MT-2 and MT-8 also check persistence and existing reporting behaviour.

## Implementation verification

The emulator passed 51 device tests, including offline four-step Undo, monthly totals, shared handles and scrolling to the first and last slots.
After adjusting the header for enlarged text, all 33 unit tests and ten targeted device tests passed.
At twice the default font scale the emulator showed the zoom controls below the date with navigation still accessible.
The accessibility tree exposed the full date and endpoint actions, and the keyboard left Save, Cancel and Delete visible.
Spoken TalkBack feedback and subjective ease of reaching the edges remain unverified.
The Pixel 6 Pro passed three isolated editor tests covering all eight ECP names in both selection states, slider cancellation, large text and a combined edit with Undo.

The user reported that Activity 9 worked well on the Pixel on 2026-12-20.
