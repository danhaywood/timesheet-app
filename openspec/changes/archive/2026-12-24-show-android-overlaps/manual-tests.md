# 24c.7d Android overlap checks

## Setup

Open `android/` in Android Studio with Java 25 and a disposable Medium Phone API 37 emulator.
Follow the [emulator workflow](../../../../docs/android-agent-workflow.md) for installation and device selection.
Use the debug variant and run individual methods of `ConnectionDialogTest` under `app/src/androidTest/java/com/danhaywood/timesheetapp/`.
Each run uses its own disposable Room store, synthetic connection and Sunday 20 December 2026.
The only data needed comes from the test methods and the [mobile response](../../../../contract/graphql/samples/mobile.response.json).
For interactive checks use a disposable source copy and insert `repeat(2400) { compose.waitForIdle(); Thread.sleep(100) }` on the test thread immediately after `zoomOut()` in `correctOverlaps` or after `openWeek()` in `inspectConcurrentLanes`.
Run the chosen method and interact during the four-minute pause.
The harness resumes its original scripted steps afterwards, so use an unmodified copy to check automation.
Start a fresh run for each scenario.
Manual expectations are *unverified* except for the emulator checks recorded below.
On the API 37 emulator I verified the Local layout at 25% zoom with enlarged text, TalkBack focus and keyboard selection of WEB Correction, both 15-minute saves and the Undo and Redo warning transitions.
Spoken audio was not checked.
The unmodified suites passed 79 JVM and 94 emulator tests.

## MT-1 — Local placement and selection

**Given** the `correctOverlaps` fixture uses one project for ANDROID Capture at 09:00–09:30 and WEB Correction at 09:00–10:00 with enlarged text and minimum zoom.

**When** you inspect the grid, tap the narrow bar alongside Capture and choose the WEB row.

**Then** Capture occupies the main lane and the project-coloured bar continues to 10:00 without widening at 09:30.
The palette remains visible.
The chooser gives each booking its times, project and origin.
The editor opens Correction and Cancel leaves both intact.

Result:

## MT-2 — Accessible correction and history

**Given** a fresh `correctOverlaps` run with TalkBack enabled on the emulator.

**When** you focus the overlap warning, activate it, select WEB Correction and use Start 15 minutes later once before saving.
Repeat the correction once, then use Undo and Redo.

**Then** both rows are distinguishable without colour.
At 09:15 the warning still indicates two affected bookings.
At 09:30 both cards are full width and the warning disappears while the edit is still pending.
Undo restores the 15-minute clash and Redo clears it.
Restore the previous TalkBack setting.

Result:

## MT-3 — Server inspection and comparison

**Given** `inspectConcurrentLanes` places Design, Build and Done at 10:00 and retains the early 04:00 booking.

**When** you open the overlapping activities list and select TDA2, then close the sheet, inspect Off grid and switch back to Local.

**Then** all three lanes have equal width and Done remains in one lane for its 15 minutes.
TDA2 shows Build and WEB with no Save action.
The early booking retains its true time.
The same date, zoom and scroll return with an empty local day and no queued change.

Result:

## MT-4 — Prevent a transferred clash

**Given** a disposable `correctOverlaps` run with an extra independent 10:00–10:30 booking inserted alongside the two test rows using a fresh UUID.
Use `web.copy(id = UUID.randomUUID().toString(), start = 600, end = 630, description = "Third")` and wait for three entries in the fixture before pausing.

**When** you hold Correction and move it 15 minutes later.

**Then** the preview explains the intersection with Third even though the overlap with Capture decreases.
Release retains all three original intervals.
Dragging the shared boundary between Correction and Third to 10:15 instead transfers 15 minutes atomically and Undo restores both.

Result:

## MT-5 — Protected work and restart

**Given** the `WeekStorageTest.correctAcrossGridEdge` fixture uses a WEB entry at 04:45–05:30 and an ANDROID entry at 05:00–06:00.

**When** you run the method with a breakpoint after reopening the database and inspect the allocation rows using Android Studio Database Inspector.

```sql
SELECT id, start, "end", origin, ticketNumbers
FROM allocations WHERE date = '2026-12-20' ORDER BY start, id;
```

**Then** the protected interval remains 285–330 and the corrected interval is 315–360.
Their original IDs, origins and ticket numbers remain intact.
The rejected extension creates no additional pending change.

Result:

## MT-6 — Ordinary day regression

**Given** the unmodified `RetrospectiveUiTest` sample has an empty quarter-hour at 10:00 and Admin at 10:15–10:30.

**When** you run `compressedTapOffersTimeOrderedChoicesWithoutChangingEntries` and `moveSharedBoundaryCancelThenSaveAndUndo` in Android Studio.

**Then** the first chooser separates the free quarter-hour from Admin and Beta.
The second test previews the pair, cancels safely on pinch and can still commit and undo a boundary move.

Result:

## Coverage

MT-1 and MT-2 cover stable lanes, selection and editor endpoints.
MT-2, MT-4 and MT-5 cover pairwise validation, history and atomic storage in `4835b21`.
MT-1 through MT-4 cover the Local and Server UI in `449ad23`, including read-only inspection.
MT-3 and MT-6 also check existing viewport, isolation and gesture behaviour.
