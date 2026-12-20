# Activity 3a manual checks

## Setup

Open `android/` in Android Studio, select the app configuration and run on the Medium Phone API 37 emulator or Pixel running Android 17.
Follow the [emulator guide](../../../../docs/android-agent-workflow.md) for a terminal launch and screenshots.
Start each check with a fresh app process showing the Friday 18 December 2026 sample at 06:00 and 100%.
Use the right-hand project palette.
All checks cover the timeline zoom UI change.
The user confirmed the slider build worked well on the Pixel 6 Pro on 20 December 2026.
Individual scenario results remain unverified on the phone.

## MT-1 — Compare timeline scales and verify the running screen independently

**Given** the sample morning, locate the Alpha architecture meeting at 09:00.
**When** you tap minus, capture 50%, then tap plus twice and scroll to centre 10:00 at 150%.
**Then** the percentage follows 50%, 100%, 150% and the meeting, gaps and cards expand together.
Compare screenshots for legible Admin at 10:15, one blank slot before it, Beta touching its end and six fixed palette labels.
Check minus is disabled at 50% and plus at 300%.
This also checks time placement, gaps and project identification.

Result:

## MT-2 — Compare timeline scales by touch

**Given** 11:00 near the centre, put fingers either side of the line.
**When** you spread slowly, reverse, then release between button stops, watch the line under your fingers.
**Then** the line stays at the midpoint without drift and the percentage remains on release.
Double-tap the time label to return to 100% at that height.
Zoom again and tap the percentage to reset around the viewport centre.
Try zooming out at 05:00 and at midnight and check that the day stops at its edges.
Slow reversal and edge behaviour by hand are unverified.

Result:

## MT-3 — Create an allocation and keep edits during the session

**Given** 150% with midday visible, find the gap before Domestic.
**When** you drag Alpha to 12:15 with one hand, release and try extending it to 12:45, then change zoom and scroll away and back.
**Then** the overlap with Domestic is rejected and exactly one new Alpha remains at 12:15–12:30.
Note any mis-taps.
One-handed accuracy is unverified.

Result:

## MT-4 — Distinguish scrolling from moving and interrupt edits

**Given** 50% with Admin visible, swipe up over a card and return to the morning.
**When** you hold Admin and drag it to 12:15, add a second finger on the grid before release and spread.
**Then** the preview disappears, zoom changes and Admin remains at 10:15 with no editor open.
Repeat with a palette drag and expect cancellation without zoom.
Repeat with a resize handle and expect cancellation with zoom (unverified).

Result:

## MT-5 — Distinguish core hours and guard existing edits

**Given** 150% scrolled to 05:00, drop Alpha at 05:00 and hold and release it to expose the handles.
**When** you extend its end to 06:15 and reduce zoom, inspect the 06:00 boundary.
**Then** one entry crosses the shading boundary and retains both endpoints.
Scroll to 19:00 and check that evening shading starts there and continues to midnight (unverified).

Result:

## MT-6 — Compare timeline scales with the slider

**Given** the morning with 10:00 near the grid centre, find the slider between minus and plus.
**When** you drag the thumb slowly to the right, reverse direction and release between presets, watch the time grid and percentage beside the date.
**Then** the grid scales around the centre while the percentage updates, and the selected value remains after release.
Tap plus to advance to the next stop, tap the percentage to return to 100% and pinch to a new value.
The slider should follow each change and the entries should remain intact.
The user reported a positive overall result without separate measurements for each step.

Result:
