# Project palette gesture checks

## Setup

Open `android/` in Android Studio with JDK 25 and run the debug app on a Medium Phone API 37 emulator.
Use a fresh working timeline with the DSP starter projects TDA1 and TDA2.
Choose an empty day such as 20 December 2026 and leave zoom at 100%.
Select 09:00–10:00 by tapping the 09:00 and 09:45 slots.
Use a separate empty date for each scenario that saves time.
These manual checks cover Manage projects offline and the Android gesture change.
Manual expectations remain unverified unless recorded below.

## MT-1 Edit from the palette

**Given** a selected 09:00–10:00 range and a known pending count from before selection.

**When** double-tapping TDA2 and cancelling the editor.

**Then** check the editor showed TDA2, the timeline is still empty, Undo availability is unchanged and the pending count has not increased.

Result:

## MT-2 Hold and then tap

**Given** a selected 09:00–10:00 range.

**When** holding TDA1 still for one second and releasing.

**Then** verify no editor or assignment appears.
Tap TDA1 once and wait for the double-tap window to end.
Verify one 09:00–10:00 booking and a single Undo removes it.

Result:

## MT-3 Save and accessible editing

**Given** the palette with no time selected.

**When** double-tapping TDA1, setting its description to Review and saving.

**Then** check that the timeline returns without a booking.
With TalkBack enabled, use the Edit TDA1 action to reopen the project and verify Review.
Cancel and verify TDA2 is unchanged.

Result:

## MT-4 Other gestures

**Given** the starter palette on an empty date with no time selected.

**When** tapping TDA1 and TDA2 in quick succession, scrolling the palette vertically and dragging a project onto the 09:00 slot.

**Then** no project editor opens and only the drag creates an entry.
Verify the existing long press on that activity still exposes resize handles and double-tapping the time axis at 150% resets zoom to 100%.

Result:

## MT-5 Tap followed by scrolling

**Given** a selected 09:00–10:00 range and a palette long enough to scroll.

**When** scrolling the palette vertically, then tapping a visible project once and immediately swiping vertically from the same tile.

**Then** the initial scroll leaves the range selected.
The completed tap assigns the range exactly once and the following swipe opens no editor.

Result:
