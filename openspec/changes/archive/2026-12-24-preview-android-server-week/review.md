# Independent review of preview-android-server-week

The baseline is proposal `f6e470a`, following `5e7b5eb` on frontend.
I reviewed the refactor `2a383f1`, preview lifecycle `303dcc3` and timeline integration `ec25a99`, including their tests and local task updates.

## Regressions introduced by this change

No findings.
I traced the shared mobile decoder and the owner checks through the week mapping, including the existing connection check and offline fixture entry points.
I checked date selection, same-day local history, status and edit guards, source switching, cache replacement, cancellation, access denial and disconnect.
The server branch of the grid omits local editing gestures and exposes inspection actions.

## Pre-existing defects

No findings in the existing paths used by this change.

## Verification and open questions

I ran `git diff --check f6e470a` and `openspec validate preview-android-server-week --strict`.
Both passed.
I reviewed the automated tests, manual rehearsal and existing connection and mapping requirements.
The implementation agent is handling the build, device suite and manual testing pack separately.
I did not independently exercise a Pixel or live service.
The restoration test in `android/app/src/androidTest/java/com/danhaywood/timesheetapp/ConnectionDialogTest.kt:203` exercises Compose state restoration.
Physical rotation during an active server request, touch selection of tightly spaced bookings and the effect of a live web edit after Refresh remain useful manual checks.

## Follow-up review of the two-row header

For `preview-android-server-week` I compared the uncommitted implementation on `4f13912` with that proposal revision, including the new header, vector resources, Compose tests, tasks and manual pack.
The approved compact layout uses a single current-source button on the 411 dp Pixel and separate segments where both fit.

### Regressions introduced by this change

#### P2 — Stop reporting a conflict after a successful save

At `android/app/src/main/java/com/danhaywood/timesheetapp/TimelineHeader.kt:155` and line 162 the initial revision checked the editor conflict flag independently of storage status.
A conflicting change invalidates the open draft and sets that flag in `android/app/src/main/java/com/danhaywood/timesheetapp/WorkingTimeline.kt:279`.
A subsequent successful save sets Ready at line 311 without clearing the flag, leaving both the compact status and its dialog reporting an unsaved edit.
At the baseline, `android/app/src/main/java/com/danhaywood/timesheetapp/WorkingDayControls.kt:64-65` restricted this warning to Refreshed.
Resolved on recheck.
Both status strings now require Refreshed, successful saves clear the flag and `android/app/src/test/java/com/danhaywood/timesheetapp/WorkingTimelineTest.kt:231-233` exercises the subsequent save.

#### P3 — Match the rehearsal to the visible source controls

In `openspec/changes/preview-android-server-week/manual-tests.md:53`, MT-2 expected a single button after rotation even when both segments fit.
At line 109 MT-7 still expected selection to replace the selector, as it did in the previous status row.
Resolved on recheck.
MT-2 now covers the selected segment on wider screens and MT-7 checks that a pending range disables the visible first-row selector while selection actions replace row two.

### Pre-existing defects

No additional findings in the baseline paths used by the revised header.

### Verification and open questions

I ran `git diff --check 4f13912` and `openspec validate preview-android-server-week --strict` successfully.
I traced both source layouts, menu routes, status details, edit guards, recovery and the shared viewport through the changed callers and inspected the Compose assertions.
I did not independently run Gradle, the device suite, TalkBack or the live Pixel rehearsal.

## Zoom reset order follow-up

I reviewed the working tree against `167b1cb` and found no regressions or pre-existing defects in this adjustment.
The shared row in `android/app/src/main/java/com/danhaywood/timesheetapp/DailyTimeline.kt:230-231` now places reset after plus, matching both delta specs and the manual rehearsal.
The assertions in `android/app/src/androidTest/java/com/danhaywood/timesheetapp/ConnectionDialogTest.kt:237-246` check placement and stable reset bounds across sources.
Strict OpenSpec validation and `git diff --check 167b1cb` passed.
I did not independently run the Android tests.
