# Daily timeline manual checks

## Setup

Use the Medium Phone API 37 emulator in portrait at 1080 × 2400, 420 dpi and default font size.
Run the app configuration from Android Studio or follow the [terminal guide](../../../../docs/android-agent-workflow.md) with JDK 25.
Each scenario starts with a fresh launch in Overview at 08:00 unless stated otherwise.
The app bundles the same eight sample entries for Friday 18 December 2026 on every launch.
No account or database is needed.
Restore any device settings you change.

## MT-1 — Display a scrollable sample day

**Given** airplane mode enabled before launch.

**When** launching the app, scrolling up to the end of the timeline and returning to the top.

**Then** Sample day and Friday 18 December 2026 are visible.
Hour marks are divided into four equal intervals.
The last Alpha allocation ends at 17:45 with a blank interval before 18:00.
The first Gamma allocation still starts at 08:15.

Result:

## MT-2 — Preserve time placement and gaps

**Given** the morning in Overview.

**When** inspecting the grid from 09:00 to 13:00.

**Then** Alpha occupies 09:00–10:00.
The blank coffee break and the following Admin entry each take one quarter-hour.
Beta begins at 10:30 as Admin ends.
The gap after Beta at 12:15 remains empty until Domestic runs from 12:30 to 13:00.

Result:

## MT-3 — Identify projects and allocations

**Given** a fresh launch in either light or dark theme.

**When** comparing the morning and afternoon cards with the palette and inspecting the semantics tree using the guide.

**Then** Alpha, Beta, Gamma, Delta, Admin and Domestic remain in the same palette positions as work scrolls.
Each card matches its project's colour and has a readable name.
The two Alpha entries have distinct times.
Admin exposes its name, 10:15–10:30 and Email as one node.

Result:

## MT-4 — Compare timeline scales

**Given** the morning in Overview.

**When** scrolling down about two intervals, switching to Detail and back, then switching to Detail again and scrolling to the end before selecting Overview.

**Then** the top quarter-hour stays stable during the first switches and Detail gives each slot more height.
At the end, Overview stops with the 18:00 label visible.
No allocation changes.

Result:

## MT-5 — Verify the running screen independently

**Given** the original activity test and the selected emulator as the only connected device.

**When** following the guide's build, test and fresh screenshot procedure at both scales.

**Then** the existing package check and the date and meeting assertions pass.
Both captures show the meeting, coffee break, Admin and right-hand palette.
Detail adds the Email description.

Result:

## MT-6 — Detect a missing expected meeting

**Given** the temporary wrong meeting description and tree logging in the guide.

**When** running the activity test and inspecting the XML and Logcat before reverting the temporary edits.

**Then** the date check passes but the meeting assertion fails despite the Alpha palette label.
The tree contains Architecture meeting.
Restore the test and verify the suite passes.

Result:

## Coverage

MT-1 through MT-4 cover the four daily timeline requirements.
MT-5 and MT-6 cover the modified Android workflow and the change to MainActivity, including the unchanged package check.
The Android Studio launch path and physical device use are unverified.
