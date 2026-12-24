# Independent review of show-android-overlaps

I compared Android at `4835b21` plus the local timeline, gesture and test changes, including untracked `OverlapControls.kt`, with proposal commit `3eda58b` on parent `f6186ff`.

## Regressions introduced by this change

### P1 — Use the actual press location for movement

`android/app/src/main/java/com/danhaywood/timesheetapp/TimelineGestures.kt:328–332,400–405` initially used the expanded tap choices to select a drag target.
At minimum zoom, holding an empty quarter-hour next to just one booking and dragging can move that neighbouring booking.
The baseline selected a movement target only when the pressed slot belonged to it.
Conversely a hold on a short card between neighbours can open the edit chooser and lose access to resize controls.
The 50% zoom hold in `android/app/src/androidTest/java/com/danhaywood/timesheetapp/RetrospectiveUiTest.kt:139–148` exercises that second path.
Use exact time and lane geometry for a hold and keep expanded options for taps.
Resolved on recheck.
The updated gesture handler at lines 332–338 requires an occupied slot and a hit in the actual drawn lane, and lines 406–411 preserve ordinary long presses even with multiple nearby choices.

## Pre-existing defects

No separate pre-existing findings.

## Verification and open questions

### P2 — Keep the outer bar's touch target inside the grid

`android/app/src/main/java/com/danhaywood/timesheetapp/BookingLanes.kt:14–21` originally expanded both edges of a 10 dp bar by 19 dp.
The rightmost bar ends just 8 dp before the lane boundary, where `android/app/src/main/java/com/danhaywood/timesheetapp/TimelineGestures.kt:328–330` stops forwarding taps.
This leaves a 37 dp target despite the 48 dp requirement for the new bars.
Resolved on recheck.
The updated bounds at lines 17–23 shift the interval inward, and `android/app/src/test/java/com/danhaywood/timesheetapp/BookingLanesTest.kt:33–39` covers the entire 48 dp interval.

I ran strict OpenSpec validation and `git diff --check 3eda58b` successfully.
I traced day comparisons, protected intervals, history, lane geometry and interaction paths.
I did not run builds, instrumentation or TalkBack independently.
The manual test pack was absent during this review.
